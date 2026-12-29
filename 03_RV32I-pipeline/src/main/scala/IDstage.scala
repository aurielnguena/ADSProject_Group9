// ADS I Class Project
// Pipelined RISC-V Core - ID Stage
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 01/09/2026 by Tobias Jauch (@tojauch)

/*
Instruction Decode (ID) Stage: decoding and operand fetch

Extracted Fields from 32-bit Instruction (see RISC-V specification for reference):
    opcode: instruction format identifier
    funct3: selects variant within instruction format
    funct7: further specifies operation type (R-type only)
    rd: destination register address
    rs1: first source register address
    rs2: second source register address
    imm: 12-bit immediate value (I-type, sign-extended)

Register File Interfaces:
    regFileReq_A, regFileResp_A: read port for rs1 operand
    regFileReq_B, regFileResp_B: read port for rs2 operand

Internal Signals:
    Combinational decoders for instructions

Functionality:
    Decode opcode to determine instruction and identify operation (ADD, SUB, XOR, ...)
    Output: uop (operation code), rd, operandA (from rs1), operandB (rs2 or immediate)

Outputs:
    uop: micro-operation code (identifies instruction type)
    rd: destination register index
    operandA: first operand
    operandB: second operand 
    XcptInvalid: exception flag for invalid instructions
*/

package core_tile

import chisel3._
import chisel3.util._
import uopc._

// -----------------------------------------
// Decode Stage
// -----------------------------------------

class ID extends Module {
  val io = IO(new Bundle {
    val instr = Input(UInt(32.W))               // instruction venant de la IF-Barrier

    // Connexions vers les deux ports de lecture du banc de registres
    val regFileReq_A  = Output(new regFileReadReq)
    val regFileResp_A = Input(new regFileReadResp)
    val regFileReq_B  = Output(new regFileReadReq)
    val regFileResp_B = Input(new regFileReadResp)

    val uop         = Output(uopc())            // quelle instruction c'est
    val rd          = Output(UInt(5.W))         // registre de destination
    val operandA    = Output(UInt(32.W))        // valeur de rs1
    val operandB    = Output(UInt(32.W))        // valeur de rs2 (type R) ou immediat (type I)
    val XcptInvalid = Output(Bool())            // 1 = instruction invalide
  })

  // Decoupage de l'instruction : la position des champs est fixee par RISC-V
  val opcode = io.instr(6, 0)
  val rd     = io.instr(11, 7)
  val funct3 = io.instr(14, 12)
  val rs1    = io.instr(19, 15)
  val rs2    = io.instr(24, 20)
  val funct7 = io.instr(31, 25)

  // Immediat de 12 bits etendu a 32 bits avec son signe : on recopie le bit 31
  // vingt fois devant (0xFFF devient 0xFFFFFFFF, donc -1).
  // Pour SLLI/SRLI/SRAI, l'ALU n'utilise que les 5 bits de poids faible.
  val imm = Cat(Fill(20, io.instr(31)), io.instr(31, 20))

  val isRType = opcode === "b0110011".U
  val isIType = opcode === "b0010011".U

  // Lecture des registres
  io.regFileReq_A.addr := rs1
  io.regFileReq_B.addr := rs2

  // Decodeur : NOP par defaut. Si aucune ligne ne correspond, uop reste NOP.
  val uop = WireDefault(uopc.NOP)

  when(isRType) {
    // Type R : funct3 et funct7 choisissent ensemble l'operation.
    // Un autre funct7 (par ex. 1 = MUL/DIV de l'extension M) n'est pas supporte.
    when(funct7 === "b0000000".U) {
      switch(funct3) {
        is("b000".U) { uop := uopc.ADD  }
        is("b001".U) { uop := uopc.SLL  }
        is("b010".U) { uop := uopc.SLT  }
        is("b011".U) { uop := uopc.SLTU }
        is("b100".U) { uop := uopc.XOR  }
        is("b101".U) { uop := uopc.SRL  }
        is("b110".U) { uop := uopc.OR   }
        is("b111".U) { uop := uopc.AND  }
      }
    }.elsewhen(funct7 === "b0100000".U) {
      switch(funct3) {
        is("b000".U) { uop := uopc.SUB }
        is("b101".U) { uop := uopc.SRA }
      }
    }
  }.elsewhen(isIType) {
    // Type I : funct3 suffit, sauf pour les decalages. Leur immediat ne fait
    // que 5 bits et les 7 bits du haut servent de funct7.
    switch(funct3) {
      is("b000".U) { uop := uopc.ADDI  }
      is("b010".U) { uop := uopc.SLTI  }
      is("b011".U) { uop := uopc.SLTIU }
      is("b100".U) { uop := uopc.XORI  }
      is("b110".U) { uop := uopc.ORI   }
      is("b111".U) { uop := uopc.ANDI  }
      is("b001".U) {
        when(funct7 === "b0000000".U) { uop := uopc.SLLI }
      }
      is("b101".U) {
        when(funct7 === "b0000000".U)      { uop := uopc.SRLI }
        .elsewhen(funct7 === "b0100000".U) { uop := uopc.SRAI }
      }
    }
  }

  // Si le decodeur n'a rien reconnu, l'instruction est invalide.
  // (Le NOP officiel de RISC-V est ADDI x0, x0, 0 : il est decode comme ADDI.)
  val invalid = uop === uopc.NOP

  io.uop         := uop
  io.XcptInvalid := invalid

  // Une instruction invalide ne doit modifier aucun registre : on met rd a 0
  // (ecrire dans x0 n'a aucun effet) et les operandes a 0 (resultat 0).
  io.rd       := Mux(invalid, 0.U, rd)
  io.operandA := Mux(invalid, 0.U, io.regFileResp_A.data)
  io.operandB := Mux(invalid, 0.U, Mux(isRType, io.regFileResp_B.data, imm))
}
