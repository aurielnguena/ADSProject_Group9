// ADS I Class Project
// Pipelined RISC-V Core - EX Stage
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 01/09/2026 by Tobias Jauch (@tojauch)

/*
Instruction Execute (EX) Stage: ALU operations and exception detection

Instantiated Modules:
    ALU: Integrate your module from Assignment02 for arithmetic/logical operations

ALU Interface:
    alu.io.operandA: first operand input
    alu.io.operandB: second operand input
    alu.io.operation: operation code controlling ALU function
    alu.io.aluResult: computation result output

Internal Signals:
    Map uopc codes to ALUOp values

Functionality:
    Map instruction uop to ALU operation code
    Pass operands to ALU
    Output results to pipeline

Outputs:
    aluResult: computation result from ALU
    exception: pass exception flag
*/

package core_tile

import chisel3._
import chisel3.util._
import Assignment02.{ALU, ALUOp}
import uopc._

// -----------------------------------------
// Execute Stage
// -----------------------------------------

class EX extends Module {
  val io = IO(new Bundle {
    val uop           = Input(uopc())
    val operandA      = Input(UInt(32.W))
    val operandB      = Input(UInt(32.W))
    val inXcptInvalid = Input(Bool())
    val aluResult     = Output(UInt(32.W))
    val exception     = Output(Bool())
  })

  // ALU de l'Assignment 02
  val alu = Module(new ALU)

  alu.io.operandA := io.operandA
  alu.io.operandB := io.operandB

  // Traduction uop -> operation de l'ALU. ADD et ADDI font le meme calcul :
  // la difference (rs2 ou immediat) a deja ete reglee dans l'etage ID.
  // Valeur par defaut ADD : elle sert pour ADD, ADDI et NOP (0 + 0 = 0).
  alu.io.operation := ALUOp.ADD
  switch(io.uop) {
    is(uopc.SUB)               { alu.io.operation := ALUOp.SUB  }
    is(uopc.SLL,  uopc.SLLI)   { alu.io.operation := ALUOp.SLL  }
    is(uopc.SLT,  uopc.SLTI)   { alu.io.operation := ALUOp.SLT  }
    is(uopc.SLTU, uopc.SLTIU)  { alu.io.operation := ALUOp.SLTU }
    is(uopc.XOR,  uopc.XORI)   { alu.io.operation := ALUOp.XOR  }
    is(uopc.SRL,  uopc.SRLI)   { alu.io.operation := ALUOp.SRL  }
    is(uopc.SRA,  uopc.SRAI)   { alu.io.operation := ALUOp.SRA  }
    is(uopc.OR,   uopc.ORI)    { alu.io.operation := ALUOp.OR   }
    is(uopc.AND,  uopc.ANDI)   { alu.io.operation := ALUOp.AND  }
  }

  io.aluResult := alu.io.aluResult
  io.exception := io.inXcptInvalid   // le flag traverse l'etage sans changement
}
