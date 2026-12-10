// ADS I Class Project
// Chisel Introduction
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 18/10/2022 by Tobias Jauch (@tojauch)

package readserial

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec


/**
  * Testeur du récepteur série (ReadSerial)
  *
  * Fonctions d'aide :
  *   start(dut)     : met reset_n = 1 (pas de reset) au début de chaque test
  *   idle(n)        : ligne au repos (rxd = 1) pendant n cycles, valid doit rester 0
  *   sendByte(x)    : bit de départ '0' + 8 bits de données (MSB en premier),
  *                    valid doit rester 0 pendant toute la transmission
  *   checkValid(x)  : au cycle juste après le dernier bit, valid = 1 et data = x.
  *                    Pendant ce cycle rxd = nextBit (1 = repos, 0 = bit de départ suivant)
  *   doReset(n)     : met reset_n = 0 pendant n cycles, valid doit être 0
  */
class ReadSerialTester extends AnyFlatSpec with ChiselScalatestTester {

  def start(dut: ReadSerial): Unit = {
    dut.io.reset_n.poke(1.U)              // 1 = pas de reset
    dut.io.rxd.poke(1.U)
  }

  // envoie un bit et avance d'un cycle d'horloge
  def sendBit(dut: ReadSerial, bit: Int): Unit = {
    dut.io.rxd.poke(bit.U)
    dut.clock.step(1)
  }

  def idle(dut: ReadSerial, cycles: Int): Unit = {
    for (_ <- 0 until cycles) {
      dut.io.rxd.poke(1.U)
      dut.io.valid.expect(false.B)
      dut.clock.step(1)
    }
  }

  // (bit de départ +) 8 bits de données, MSB en premier ; valid reste à 0
  def sendByte(dut: ReadSerial, byte: Int, withStart: Boolean = true): Unit = {
    if (withStart) {
      dut.io.valid.expect(false.B)
      sendBit(dut, 0)                     // bit de départ
    }
    for (i <- 7 to 0 by -1) {
      dut.io.valid.expect(false.B)
      sendBit(dut, (byte >> i) & 1)       // bit de données i
    }
  }

  def checkValid(dut: ReadSerial, byte: Int, nextBit: Int = 1): Unit = {
    dut.io.rxd.poke(nextBit.U)
    dut.io.valid.expect(true.B)
    dut.io.data.expect(byte.U)
    dut.clock.step(1)
  }

  // reset_n = 0 pendant 'cycles' cycles (rxd = rxdDuringReset), puis reset_n = 1
  def doReset(dut: ReadSerial, cycles: Int = 1, rxdDuringReset: Int = 1): Unit = {
    dut.io.reset_n.poke(0.U)
    dut.io.rxd.poke(rxdDuringReset.U)
    for (_ <- 0 until cycles) {
      dut.io.valid.expect(false.B)        // valid = 0 pendant le reset
      dut.clock.step(1)
    }
    dut.io.reset_n.poke(1.U)
  }

  "ReadSerial" should "receive a single byte" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 3)
      sendByte(dut, 0xA5)          // 1010_0101
      checkValid(dut, 0xA5)
      idle(dut, 4)                 // valid n'est resté à 1 qu'un seul cycle
    }
  }

  it should "receive the edge values 0x00 and 0xFF" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 2)
      // 0x00 : les bits de données ressemblent à des bits de départ
      sendByte(dut, 0x00)
      checkValid(dut, 0x00)
      idle(dut, 2)
      // 0xFF : les bits de données ressemblent à une ligne au repos
      sendByte(dut, 0xFF)
      checkValid(dut, 0xFF)
      idle(dut, 2)
    }
  }

  it should "receive back-to-back bytes without idle in between" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 2)
      sendByte(dut, 0x3C)
      // le bit de départ suivant arrive dans le même cycle où valid = 1
      checkValid(dut, 0x3C, nextBit = 0)
      sendByte(dut, 0x81, withStart = false)
      checkValid(dut, 0x81, nextBit = 0)
      sendByte(dut, 0x7E, withStart = false)
      checkValid(dut, 0x7E)
      idle(dut, 2)
    }
  }

  it should "abort a transmission when reset_n = 0" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 2)
      // début de transmission : bit de départ + seulement 4 bits de données
      sendBit(dut, 0)
      sendBit(dut, 1); sendBit(dut, 1); sendBit(dut, 0); sendBit(dut, 1)

      doReset(dut, 1)              // reset pendant 1 cycle

      // les bits restants n'arrivent pas (ligne au repos) : rien ne doit être reçu
      idle(dut, 10)

      // une nouvelle transmission complète fonctionne normalement
      sendByte(dut, 0x5A)
      checkValid(dut, 0x5A)
      idle(dut, 2)
    }
  }

  it should "not finish the old byte after a reset, even if bits keep coming" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 2)
      // bit de départ + 5 bits de données de 0xFF
      sendBit(dut, 0)
      for (_ <- 0 until 5) sendBit(dut, 1)

      doReset(dut, 1)

      // les 3 derniers '1' arrivent quand même : c'est une ligne au repos
      // pour le récepteur, donc valid doit rester 0
      idle(dut, 3)
      idle(dut, 8)
    }
  }

  it should "force valid to 0 if reset_n = 0 in the cycle where valid would be 1" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 2)
      sendByte(dut, 0xC3)
      // ce cycle-ci, valid serait à 1, mais reset_n = 0 -> valid = 0
      doReset(dut, 1)
      idle(dut, 3)
      sendByte(dut, 0xC3)
      checkValid(dut, 0xC3)
      idle(dut, 2)
    }
  }

  it should "ignore rxd while reset_n = 0 (long reset)" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      idle(dut, 2)
      // reset pendant 12 cycles alors que rxd = 0 (ressemble à des bits de départ)
      doReset(dut, 12, rxdDuringReset = 0)
      // après le reset, la ligne est au repos : rien ne doit être reçu
      idle(dut, 12)
      sendByte(dut, 0x96)
      checkValid(dut, 0x96)
      idle(dut, 2)
    }
  }

  it should "receive many random bytes with random idle gaps" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      start(dut)
      val rnd = new scala.util.Random(42)
      idle(dut, 1)
      for (_ <- 0 until 50) {
        val byte = rnd.nextInt(256)
        sendByte(dut, byte)
        checkValid(dut, byte)
        idle(dut, rnd.nextInt(3) + 1)
      }
    }
  }
}
