package divider

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

// ===========================================================================
// Tests du diviseur signe (tache 2.4). Il y a 9 tests, numerotes ci-dessous.
// Les tests 1 a 8 testent chaque petit module tout seul ; le test 9 teste
// le diviseur complet. Rappel chiseltest : poke = mettre une valeur sur une
// entree, expect = verifier une sortie, clock.step(n) = avancer de n cycles.
// Chaque test commence par 1 cycle de reset automatique (signal "reset").
//
// Pour obtenir les waveforms (.vcd) dans test_run_dir/ :
//   sbt "testOnly divider.* -- -DwriteVcd=1"
// ===========================================================================
class SIntDividerTest extends AnyFlatSpec with ChiselScalatestTester {
  // TEST 1 : (-8) / (-2) = +4 -> le quotient est positif, donc q_sign doit valoir 0.
  // Pas d'horloge : SignCalc est combinatoire, la sortie se lit tout de suite.
  "SignCalc" should "handle two negative operands" in {
    test(new SignCalc) { dut =>
      dut.io.a.poke(-8.S)
      dut.io.b.poke(-2.S)
      dut.io.q_sign.expect(false.B)
    }
  }

  // TEST 2 : (-8) / 2 -> le reste a le signe du dividende (-8), donc r_sign = 1.
  it should "use the dividend sign for the remainder" in {
    test(new SignCalc) { dut =>
      dut.io.a.poke(-8.S)
      dut.io.b.poke(2.S)
      dut.io.r_sign.expect(true.B)
    }
  }

  // TEST 3 : la valeur absolue de -5 doit etre 5.
  "ToUnsigned" should "convert a negative value" in {
    test(new ToUnsigned) { dut =>
      dut.io.valueIn.poke(-5.S)
      dut.io.valueOut.expect(5.U)
    }
  }

  // TEST 4 : valueIn = 10 avec sign = 1 doit donner -10.
  "ToSigned" should "output negative sign" in {
    test(new ToSigned) { dut =>
      dut.io.valueIn.poke(10.U)
      dut.io.sign.poke(true.B)
      dut.io.valueOut.expect(-10.S)
    }
  }

  // TEST 5 : on charge 0x1234 (load = 1) ; apres UN front d'horloge le registre
  // doit contenir 0x12340000 (moitie haute).
  // Waveform : regarder io_load, io_dataLoad et io_dataOut autour du 1er front
  // apres le reset. Avec le bug, io_dataOut montre 0x00001234.
  "DivisorRegister" should "load the upper half" in {
    test(new DivisorRegister) { dut =>
      dut.io.load.poke(true.B)
      dut.io.dataLoad.poke("h1234".U)
      dut.clock.step()
      dut.io.dataOut.expect("h12340000".U)
    }
  }

  // TEST 6 : on fait entrer un 1 puis quinze 0. Apres 16 fronts, ce 1 doit etre
  // arrive tout a gauche : 0x8000.
  // Waveform : io_dataOut double a chaque front (0x0001, 0x0002, ... 0x4000).
  // Avec le bug, au 16e front on voit 0x0000 au lieu de 0x8000 (le 1 est perdu).
  "QuotientRegister" should "retain the top bit" in {
    test(new QuotientRegister) { dut =>
      dut.io.dataIn.poke(true.B)
      dut.clock.step()
      dut.io.dataIn.poke(false.B)
      dut.clock.step(15)
      dut.io.dataOut.expect("h8000".U)
    }
  }

  // TEST 7 : write = 1 doit choisir dataWrite (123) et pas dataIn (456).
  // Waveform : apres le front, io_dataOut doit valoir 123 (0x7B). Avec le bug
  // on voit 456 (0x1C8).
  "RemainderRegister" should "write the selected value" in {
    test(new RemainderRegister) { dut =>
      dut.io.write.poke(true.B)
      dut.io.dataWrite.poke(123.U)
      dut.io.dataIn.poke(456.U)
      dut.clock.step()
      dut.io.dataOut.expect(123.U)
    }
  }

  // TEST 8 : apres io_rst, valid doit rester a 0 pendant 17 cycles puis passer
  // a 1 au 18e (1 cycle de chargement + 17 etapes de calcul).
  // Waveform : compter les fronts sur "iteration" (0, 1, 2 ... 18) et regarder
  // quand io_valid monte. Avec le bug, io_valid monte quand iteration = 17,
  // un cycle trop tot.
  "Controller" should "assert valid after 18 cycles" in {
    test(new Controller) { dut =>
      dut.io.a.poke(0.U)
      dut.io.b.poke(1.U)
      dut.io.rst.poke(true.B)
      dut.clock.step()
      dut.io.rst.poke(false.B)
      dut.clock.step(17)
      dut.io.valid.expect(false.B)
      dut.clock.step()
      dut.io.valid.expect(true.B)
    }
  }

  // TEST 9 : le diviseur complet sur 5 cas limites. Pour chaque cas : on met a
  // et b, on attend 18 cycles, puis on verifie valid, q et r.
  //   -32768 / -1 = 32768, qui ne tient pas sur 16 bits signes -> -32768 (debordement)
  //   -32768 /  3 = -10922 reste -2
  //    32767 /  1 = 32767 reste 0
  //       17 / -5 = -3 reste 2
  //        0 /  0 = q = -1 (tous les bits a 1, comportement de la methode), r = 0
  // Ce test passe tout seul quand les tests 1 a 8 passent.
  "SIntDivider" should "cover some signed division edge cases" in {
    test(new SIntDivider) { dut =>
      dut.io.rst.poke(true.B)
      dut.clock.step(1)
      dut.io.rst.poke(false.B)

      dut.io.a.poke(-32768.S)
      dut.io.b.poke(-1.S)
      dut.clock.step(18)
      dut.io.valid.expect(true.B)
      dut.io.q.expect(-32768.S)
      dut.io.r.expect(0.S)

      dut.io.a.poke(-32768.S)
      dut.io.b.poke(3.S)
      dut.clock.step(18)
      dut.io.valid.expect(true.B)
      dut.io.q.expect(-10922.S)
      dut.io.r.expect(-2.S)

      dut.io.a.poke(32767.S)
      dut.io.b.poke(1.S)
      dut.clock.step(18)
      dut.io.valid.expect(true.B)
      dut.io.q.expect(32767.S)
      dut.io.r.expect(0.S)

      dut.io.a.poke(17.S)
      dut.io.b.poke(-5.S)
      dut.clock.step(18)
      dut.io.valid.expect(true.B)
      dut.io.q.expect(-3.S)
      dut.io.r.expect(2.S)

      dut.io.a.poke(0.S)
      dut.io.b.poke(0.S)
      dut.clock.step(18)
      dut.io.valid.expect(true.B)
      dut.io.q.expect(-1.S)
      dut.io.r.expect(0.S)
    }
  }
}
