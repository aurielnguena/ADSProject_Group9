// ADS I Class Project
// Chisel Introduction
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 18/10/2022 by Tobias Jauch (@tojauch)

package adder

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec


/** 
  * Full adder tester
  * Exhaustive test: all 8 input combinations of table 2.
  */
class FullAdderTester extends AnyFlatSpec with ChiselScalatestTester {

  "FullAdder" should "work" in {
    test(new FullAdder).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

      // truth table: (a, b, ci, s, co)
      val truthTable = Seq(
        (0, 0, 0, 0, 0),
        (0, 0, 1, 1, 0),
        (0, 1, 0, 1, 0),
        (0, 1, 1, 0, 1),
        (1, 0, 0, 1, 0),
        (1, 0, 1, 0, 1),
        (1, 1, 0, 0, 1),
        (1, 1, 1, 1, 1)
      )

      for ((a, b, ci, s, co) <- truthTable) {
        dut.io.a.poke(a.U)
        dut.io.b.poke(b.U)
        dut.io.ci.poke(ci.U)
        dut.io.s.expect(s.U)
        dut.io.co.expect(co.U)
        dut.clock.step(1)
      }
    }
  } 
}
