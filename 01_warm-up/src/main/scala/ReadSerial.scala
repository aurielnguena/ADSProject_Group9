// ADS I Class Project
// Chisel Introduction
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 18/10/2022 by Tobias Jauch (@tojauch)

package readserial

import chisel3._
import chisel3.util._

/*
 * Reset (figure 5 de l'énoncé) :
 *   reset_n est une ENTRÉE explicite du ReadSerial. Elle va vers le Controller
 *   et vers le Counter (pas vers le Shift register).
 *   Le "_n" veut dire "actif à l'état bas" : reset_n = 0 -> reset, reset_n = 1 -> fonctionnement normal.
 *   Pendant un reset : la transmission en cours est annulée (le compteur repart à 0,
 *   le contrôleur retourne en attente) et valid = 0. Après le reset, il faut un
 *   nouveau bit de départ '0' sur rxd pour recevoir un octet.
 *
 *   Si ton tuteur veut un reset actif à l'état HAUT (1 = reset), il suffit de remplacer
 *   "io.reset_n === 0.U" par "io.reset_n === 1.U" dans le Controller et le Counter.
 */

/** Contrôleur : attend le bit de départ (0), puis active le compteur pendant les 8 bits de données */
class Controller extends Module {
  val io = IO(new Bundle {
    val reset_n = Input(UInt(1.W))   // reset actif à 0
    val rxd     = Input(UInt(1.W))   // ligne série
    val cnt_s   = Input(Bool())      // du compteur : le 8e bit arrive maintenant
    val cnt_en  = Output(Bool())     // vers le compteur : compter les bits
    val valid   = Output(Bool())     // un octet complet est prêt sur data
  })

  val rst = io.reset_n === 0.U       // true pendant le reset

  val sIdle :: sReceiving :: Nil = Enum(2)
  val state    = RegInit(sIdle)
  val validReg = RegInit(false.B)

  // valeurs par défaut
  validReg  := false.B
  io.cnt_en := false.B

  when(rst) {
    // reset : on annule tout et on retourne en attente du bit de départ
    state     := sIdle
    validReg  := false.B
    io.cnt_en := false.B
  } .otherwise {
    switch(state) {
      is(sIdle) {
        when(io.rxd === 0.U) { state := sReceiving }   // bit de départ détecté
      }
      is(sReceiving) {
        io.cnt_en := true.B
        when(io.cnt_s) {               // dernier bit de données
          state    := sIdle
          validReg := true.B           // valid = 1 au cycle suivant
        }
      }
    }
  }

  // valid est forcé à 0 tout de suite pendant le reset
  io.valid := validReg && !rst
}

/** Compteur : compte les 8 bits reçus (0 à 7) */
class Counter extends Module {
  val io = IO(new Bundle {
    val reset_n = Input(UInt(1.W))   // reset actif à 0
    val cnt_en  = Input(Bool())
    val cnt_s   = Output(Bool())
  })

  val rst   = io.reset_n === 0.U
  val count = RegInit(0.U(3.W))      // 3 bits suffisent pour 0..7

  when(rst) {
    count := 0.U                     // reset : le compteur repart à 0
  } .elsewhen(io.cnt_en) {
    count := count + 1.U             // 7 + 1 revient à 0 (registre de 3 bits)
  } .otherwise {
    count := 0.U
  }

  io.cnt_s := io.cnt_en && (count === 7.U) && !rst
}

/** Registre à décalage : fait entrer un bit de rxd à chaque cycle (MSB en premier) */
class ShiftRegister extends Module {
  val io = IO(new Bundle {
    val rxd  = Input(UInt(1.W))
    val data = Output(UInt(8.W))
  })
  val shiftReg = RegInit(0.U(8.W))
  shiftReg := Cat(shiftReg(6, 0), io.rxd)
  io.data  := shiftReg
}

/** Module principal : relie les trois blocs comme dans la figure 5 */
class ReadSerial extends Module {
  val io = IO(new Bundle {
    val reset_n = Input(UInt(1.W))   // reset actif à 0 (figure 5)
    val rxd     = Input(UInt(1.W))
    val valid   = Output(Bool())
    val data    = Output(UInt(8.W))
  })

  val controller = Module(new Controller())
  val counter    = Module(new Counter())
  val shiftReg   = Module(new ShiftRegister())

  // reset_n va vers le contrôleur et le compteur
  controller.io.reset_n := io.reset_n
  counter.io.reset_n    := io.reset_n

  controller.io.rxd   := io.rxd
  controller.io.cnt_s := counter.io.cnt_s
  counter.io.cnt_en   := controller.io.cnt_en
  shiftReg.io.rxd     := io.rxd

  io.valid := controller.io.valid
  io.data  := shiftReg.io.data
}
