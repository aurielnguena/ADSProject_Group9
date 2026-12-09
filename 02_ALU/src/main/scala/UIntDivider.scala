package divider

import chisel3._
import chisel3.util._
import Assignment02.{ALU, ALUOp}

// ===========================================================================
// UIntDivider : division de deux nombres NON signes sur 16 bits, par la
// methode "avec restauration" vue en cours (slides 4-46 et 4-47).
// C'est la meme idee que la division posee a la main, mais en binaire :
// a chaque cycle on essaie de soustraire le diviseur du reste.
//  - Si le resultat est >= 0 : la soustraction "passe", bit de quotient = 1.
//  - Si le resultat est < 0  : elle ne passe pas, on garde l'ancien reste
//                              (restauration), bit de quotient = 0.
// Puis on decale le diviseur d'un bit vers la droite et on recommence.
// Ce module ne fait que relier les entrees/sorties au Controller.
// ===========================================================================
class UIntDivider extends Module {
  val io = IO(new Bundle {
    val a = Input(UInt(16.W))      // dividende
    val b = Input(UInt(16.W))      // diviseur
    val rst = Input(Bool())        // 1 = recommencer
    val q = Output(UInt(16.W))     // quotient
    val r = Output(UInt(16.W))     // reste
    val valid = Output(Bool())     // 1 = resultat pret
  })

  val controller = Module(new Controller)
  controller.io.a := io.a
  controller.io.b := io.b
  controller.io.rst := io.rst
  io.q := controller.io.q
  io.r := controller.io.r
  io.valid := controller.io.valid
}

// ---------------------------------------------------------------------------
// Controller : le "chef d'orchestre" de la division (figure 2 de l'enonce).
// Il compte les cycles avec le registre "iteration" :
//   iteration = 0       : chargement. Reste <- a, Diviseur <- b decale de
//                         16 bits vers la gauche (b * 2^16).
//   iteration = 1 .. 17 : 17 etapes de soustraction (16 bits + 1).
//                         L'ALU calcule Reste - Diviseur.
//   iteration = 18      : resultat pret -> valid = 1, et on charge deja
//                         la division suivante (iteration repart a 1).
// ---------------------------------------------------------------------------
class Controller extends Module {
  val io = IO(new Bundle {
    val a = Input(UInt(16.W))
    val b = Input(UInt(16.W))
    val rst = Input(Bool())
    val q = Output(UInt(16.W))
    val r = Output(UInt(16.W))
    val valid = Output(Bool())
  })

  val alu = Module(new ALU)                          // l'ALU de la tache 2.2 fait la soustraction
  val divisorRegister = Module(new DivisorRegister)
  val quotientRegister = Module(new QuotientRegister)
  val remainderRegister = Module(new RemainderRegister)
  val iteration = RegInit(0.U(5.W))                  // compteur de cycles (0 a 18)

  // L'ALU calcule toujours Reste - Diviseur
  alu.io.operandA := remainderRegister.io.dataOut
  alu.io.operandB := divisorRegister.io.dataOut
  alu.io.operation := ALUOp.SUB
  remainderRegister.io.dataIn := alu.io.aluResult   // nouveau reste possible = resultat de l'ALU
  remainderRegister.io.dataWrite := io.a            // valeur chargee au debut = dividende a
  divisorRegister.io.dataLoad := io.b
  io.q := quotientRegister.io.dataOut
  io.r := remainderRegister.io.dataOut(15, 0)

  // Valeurs par defaut (remplacees plus bas selon le cycle)
  io.valid := false.B
  remainderRegister.io.write := false.B
  divisorRegister.io.load := false.B
  quotientRegister.io.dataIn := false.B

  when(io.rst) {
    iteration := 0.U                                 // recommencer au chargement
  }.otherwise {
    when(iteration === 0.U) {
      // Cycle de chargement : Reste <- a, Diviseur <- b << 16
      remainderRegister.io.write := true.B
      divisorRegister.io.load := true.B
      iteration := iteration + 1.U
    }.elsewhen(iteration === 18.U) {   // FIX: 1 cycle de chargement + 17 iterations -> resultat pret au cycle 18
      // Resultat pret : on le signale et on charge deja la division suivante
      remainderRegister.io.write := true.B
      divisorRegister.io.load := true.B
      io.valid := true.B
      iteration := 1.U
    }.otherwise {
      // Une etape de division
      remainderRegister.io.dataWrite := remainderRegister.io.dataOut   // "garder l'ancien reste"
      when(alu.io.aluResult(31)) {
        // Bit 31 = 1 : Reste - Diviseur est negatif -> on garde l'ancien
        // reste (restauration) et le bit de quotient vaut 0
        remainderRegister.io.write := true.B
        quotientRegister.io.dataIn := false.B
      }.otherwise {
        // Resultat >= 0 : le nouveau reste est Reste - Diviseur, bit = 1
        remainderRegister.io.write := false.B
        quotientRegister.io.dataIn := true.B
      }
      iteration := iteration + 1.U
    }
  }
}

// ---------------------------------------------------------------------------
// DivisorRegister : registre 32 bits qui contient le diviseur.
//  - load = 1 : on charge b dans la moitie HAUTE (b * 2^16).
//    Exemple : b = 0x1234 -> 0x12340000.
//  - load = 0 : a chaque cycle, decalage d'un bit vers la droite
//    (le diviseur est divise par 2, comme quand on avance d'une colonne
//    dans une division posee).
// ---------------------------------------------------------------------------
class DivisorRegister extends Module {
  val io = IO(new Bundle {
    val load = Input(Bool())
    val dataLoad = Input(UInt(16.W))
    val dataOut = Output(UInt(32.W))
  })
  val reg = RegInit(0.U(32.W))
  when(io.load) {
    reg := Cat(io.dataLoad, 0.U(16.W))   // FIX: le diviseur est charge dans la moitie haute
  }.otherwise {
    reg := Cat(0.U, reg(31, 1))          // decalage a droite d'un bit
  }
  io.dataOut := reg
}

// ---------------------------------------------------------------------------
// QuotientRegister : registre a decalage de 16 bits qui construit le
// quotient bit par bit. A chaque cycle, tout se decale d'un cran vers la
// gauche et le nouveau bit (dataIn) entre a droite.
// Exemple : on entre 1 puis quinze 0 -> 0x0001, 0x0002, ..., 0x8000.
// ---------------------------------------------------------------------------
class QuotientRegister extends Module {
  val io = IO(new Bundle {
    val dataIn = Input(Bool())
    val dataOut = Output(UInt(16.W))
  })
  val reg = RegInit(0.U(16.W))
  reg := Cat(reg(14, 0), io.dataIn)   // FIX: garder 15 bits + 1 nouveau = 16 bits
  io.dataOut := reg
}

// ---------------------------------------------------------------------------
// RemainderRegister : registre 32 bits qui contient le reste.
// A chaque front d'horloge il choisit entre deux valeurs (multiplexeur) :
//  - write = 1 : il prend dataWrite (au chargement : a ; pendant la
//                division : l'ancien reste, c.-a-d. "restaurer")
//  - write = 0 : il prend dataIn (le resultat de la soustraction de l'ALU)
// ---------------------------------------------------------------------------
class RemainderRegister extends Module {
  val io = IO(new Bundle {
    val write = Input(Bool())
    val dataWrite = Input(UInt(32.W))
    val dataIn = Input(UInt(32.W))
    val dataOut = Output(UInt(32.W))
  })
  val reg = RegInit(0.U(32.W))
  when(io.write) {
    reg := io.dataWrite   // FIX: write = 1 selectionne dataWrite (entrees inversees)
  }.otherwise {
    reg := io.dataIn
  }
  io.dataOut := reg
}
