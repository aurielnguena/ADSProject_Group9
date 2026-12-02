package readserial

import chisel3._
import chisel3.util._

// Contrôleur : attend le bit de départ (0), puis reçoit 8 bits
class Controller extends Module {
  val io = IO(new Bundle {
    val rxd    = Input(UInt(1.W))
    val cnt_s  = Input(Bool())
    val cnt_en = Output(Bool())
    val valid  = Output(Bool())
  })
  val sIdle :: sReceiving :: Nil = Enum(2)
  val state    = RegInit(sIdle)
  val validReg = RegInit(false.B)

  validReg  := false.B
  io.cnt_en := false.B

  switch(state) {
    is(sIdle) {
      when(io.rxd === 0.U) { state := sReceiving }
    }
    is(sReceiving) {
      io.cnt_en := true.B
      when(io.cnt_s) {
        state    := sIdle
        validReg := true.B
      }
    }
  }
  io.valid := validReg
}

// Compteur : compte les 8 bits reçus (0 à 7)
class Counter extends Module {
  val io = IO(new Bundle {
    val cnt_en = Input(Bool())
    val cnt_s  = Output(Bool())
  })
  val count = RegInit(0.U(3.W))
  when(io.cnt_en) { count := count + 1.U } .otherwise { count := 0.U }
  io.cnt_s := io.cnt_en && (count === 7.U)
}

// Registre à décalage : fait entrer un bit à chaque cycle
class ShiftRegister extends Module {
  val io = IO(new Bundle {
    val rxd  = Input(UInt(1.W))
    val data = Output(UInt(8.W))
  })
  val shiftReg = RegInit(0.U(8.W))
  shiftReg := Cat(shiftReg(6, 0), io.rxd)
  io.data  := shiftReg
}

// Module principal : relie les trois blocs
class ReadSerial extends Module {
  val io = IO(new Bundle {
    val rxd   = Input(UInt(1.W))
    val valid = Output(Bool())
    val data  = Output(UInt(8.W))
  })
  val controller = Module(new Controller())
  val counter    = Module(new Counter())
  val shiftReg   = Module(new ShiftRegister())

  controller.io.rxd   := io.rxd
  controller.io.cnt_s := counter.io.cnt_s
  counter.io.cnt_en   := controller.io.cnt_en
  shiftReg.io.rxd     := io.rxd

  io.valid := controller.io.valid
  io.data  := shiftReg.io.data
}