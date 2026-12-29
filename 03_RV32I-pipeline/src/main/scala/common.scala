// ADS I Class Project
// Pipelined RISC-V Core - Common Definitions
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 01/09/2026 by Tobias Jauch (@tojauch)

/*
Global Definitions and Data Types

Enumerations:
    uopc: ChiselEnum defining micro-operation codes for all supported RV32I instructions:
        R-type instructions 
        I-type instructions
        NOP (no operation, default case)

This enum is used throughout the pipeline:
    Decode stage assigns uop based on instruction fields
    Execute stage maps uop to ALU operations
*/

package core_tile

import chisel3._
import chisel3.experimental.ChiselEnum

// -----------------------------------------
// Global Definitions and Data Types
// -----------------------------------------

// uopc : la liste des instructions que notre coeur sait executer.
// L'etage ID choisit une de ces valeurs, l'etage EX la traduit ensuite en
// operation de l'ALU. Dans une waveform on voit le numero (ADD = 0, SUB = 1, ...).
object uopc extends ChiselEnum {
  // Type R : les deux operandes viennent des registres rs1 et rs2
  val ADD, SUB, SLL, SLT, SLTU, XOR, SRL, SRA, OR, AND = Value
  // Type I : le deuxieme operande est un immediat contenu dans l'instruction
  val ADDI, SLTI, SLTIU, XORI, ORI, ANDI, SLLI, SRLI, SRAI = Value
  // NOP : valeur par defaut, utilisee aussi pour une instruction invalide
  val NOP = Value
}
