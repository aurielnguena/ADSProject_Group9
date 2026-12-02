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
  * 4-bit adder tester
  *
  * Two nested loops over all 4-bit unsigned values (0 to 15), i.e. 256 cases.
  * Two scenarios:
  *   - a + b <= 15 : no overflow, s = a + b,      co = 0
  *   - a + b >= 16 : overflow,    s = a + b - 16, co = 1
  */
class FourBitAdderTester extends AnyFlatSpec with ChiselScalatestTester {

  "4-bit Adder" should "work" in {
    test(new FourBitAdder).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

      for (a <- 0 to 15) {
        for (b <- 0 to 15) {
          val sum = a + b

          dut.io.a.poke(a.U)
          dut.io.b.poke(b.U)

          if (sum > 15) {
            // overflow: the result does not fit into 4 bits
            dut.io.s.expect((sum - 16).U)
            dut.io.co.expect(1.U)
          } else {
            dut.io.s.expect(sum.U)
            dut.io.co.expect(0.U)
          }
          dut.clock.step(1)
        }
      }
    } 
  }
}
