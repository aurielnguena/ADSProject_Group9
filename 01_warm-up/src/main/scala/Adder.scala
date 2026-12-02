package adder

import chisel3._
import chisel3.util._

// Demi-additionneur : s = a XOR b, co = a AND b
class HalfAdder extends Module {
  val io = IO(new Bundle {
    val a  = Input(UInt(1.W))
    val b  = Input(UInt(1.W))
    val s  = Output(UInt(1.W))
    val co = Output(UInt(1.W))
  })
  io.s  := io.a ^ io.b
  io.co := io.a & io.b
}

// Additionneur complet : deux demi-additionneurs + un OU
class FullAdder extends Module {
  val io = IO(new Bundle {
    val a  = Input(UInt(1.W))
    val b  = Input(UInt(1.W))
    val ci = Input(UInt(1.W))
    val s  = Output(UInt(1.W))
    val co = Output(UInt(1.W))
  })
  val ha1 = Module(new HalfAdder())
  val ha2 = Module(new HalfAdder())
  ha1.io.a := io.a
  ha1.io.b := io.b
  ha2.io.a := ha1.io.s
  ha2.io.b := io.ci
  io.s  := ha2.io.s
  io.co := ha1.io.co | ha2.io.co
}

// Additionneur 4 bits : la retenue passe d'un étage au suivant
class FourBitAdder extends Module {
  val io = IO(new Bundle {
    val a  = Input(UInt(4.W))
    val b  = Input(UInt(4.W))
    val s  = Output(UInt(4.W))
    val co = Output(UInt(1.W))
  })
  val ha  = Module(new HalfAdder())
  val fa1 = Module(new FullAdder())
  val fa2 = Module(new FullAdder())
  val fa3 = Module(new FullAdder())
  ha.io.a := io.a(0)
  ha.io.b := io.b(0)
  fa1.io.a := io.a(1); fa1.io.b := io.b(1); fa1.io.ci := ha.io.co
  fa2.io.a := io.a(2); fa2.io.b := io.b(2); fa2.io.ci := fa1.io.co
  fa3.io.a := io.a(3); fa3.io.b := io.b(3); fa3.io.ci := fa2.io.co
  io.s  := Cat(fa3.io.s, fa2.io.s, fa1.io.s, ha.io.s)
  io.co := fa3.io.co
}