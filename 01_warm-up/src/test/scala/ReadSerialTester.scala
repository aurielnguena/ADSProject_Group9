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
  * read serial tester
  *
  * Helper functions keep the tests readable:
  *   idle(n)        : keep the line high for n cycles, valid must stay 0
  *   sendByte(x)    : start bit '0' + 8 data bits (MSB first), valid must stay 0
  *                    during the whole transmission
  *   checkValid(x)  : in the cycle right after the last data bit, valid = 1 and
  *                    data = x. This cycle is also consumed: rxd is driven with
  *                    nextBit (1 = idle, 0 = start bit of the next byte)
  */
class ReadSerialTester extends AnyFlatSpec with ChiselScalatestTester {

  // sends one bit and advances one clock cycle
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

  // (start bit +) 8 data bits, MSB first; valid must stay low meanwhile
  def sendByte(dut: ReadSerial, byte: Int, withStart: Boolean = true): Unit = {
    if (withStart) {
      dut.io.valid.expect(false.B)
      sendBit(dut, 0)                     // start bit
    }
    for (i <- 7 to 0 by -1) {
      dut.io.valid.expect(false.B)
      sendBit(dut, (byte >> i) & 1)       // data bit i
    }
  }

  def checkValid(dut: ReadSerial, byte: Int, nextBit: Int = 1): Unit = {
    dut.io.rxd.poke(nextBit.U)
    dut.io.valid.expect(true.B)
    dut.io.data.expect(byte.U)
    dut.clock.step(1)
  }

  "ReadSerial" should "receive a single byte" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      idle(dut, 3)
      sendByte(dut, 0xA5)          // 1010_0101
      checkValid(dut, 0xA5)
      idle(dut, 4)                 // valid was high for only one cycle
    }
  }

  it should "receive the edge values 0x00 and 0xFF" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      idle(dut, 2)
      // 0x00: the data bits look like start bits, must not restart the transmission
      sendByte(dut, 0x00)
      checkValid(dut, 0x00)
      idle(dut, 2)
      // 0xFF: the data bits look like an idle line
      sendByte(dut, 0xFF)
      checkValid(dut, 0xFF)
      idle(dut, 2)
    }
  }

  it should "receive back-to-back bytes without idle in between" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      idle(dut, 2)
      sendByte(dut, 0x3C)
      // the next start bit is sent in the same cycle in which valid is high
      checkValid(dut, 0x3C, nextBit = 0)    // start bit of the 2nd byte
      sendByte(dut, 0x81, withStart = false)
      checkValid(dut, 0x81, nextBit = 0)    // and a 3rd one right away
      sendByte(dut, 0x7E, withStart = false)
      checkValid(dut, 0x7E)
      idle(dut, 2)
    }
  }

  it should "abort a transmission on reset" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      idle(dut, 2)
      // start a transmission and send only 4 data bits
      sendBit(dut, 0)
      sendBit(dut, 1); sendBit(dut, 1); sendBit(dut, 0); sendBit(dut, 1)

      // reset for one cycle
      dut.reset.poke(true.B)
      dut.io.rxd.poke(1.U)
      dut.clock.step(1)
      dut.reset.poke(false.B)
      dut.io.valid.expect(false.B)

      // the remaining bits of the aborted transmission arrive while the line
      // is idle-high: nothing may be received
      idle(dut, 6)

      // a complete new transmission works normally
      sendByte(dut, 0x5A)
      checkValid(dut, 0x5A)
      idle(dut, 2)
    }
  }

  it should "receive many random bytes with random idle gaps" in {
    test(new ReadSerial).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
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
