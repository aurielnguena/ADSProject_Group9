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
  * Half adder tester
  * Exhaustive test: all 4 input combinations of table 1.
  */
class HalfAdderTester extends AnyFlatSpec with ChiselScalatestTester {

  "HalfAdder" should "work" in {
    test(new HalfAdder).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

      // truth table: (a, b, s, co)
      val truthTable = Seq(
        (0, 0, 0, 0),
        (0, 1, 1, 0),
        (1, 0, 1, 0),
        (1, 1, 0, 1)
      )

      for ((a, b, s, co) <- truthTable) {
        dut.io.a.poke(a.U)
        dut.io.b.poke(b.U)
        // combinational: no clock step needed before checking the outputs
        dut.io.s.expect(s.U)
        dut.io.co.expect(co.U)
        dut.clock.step(1)   // only so that each case is visible in the waveform
      }
    }
  } 
}
