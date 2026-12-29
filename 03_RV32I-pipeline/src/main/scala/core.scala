// ADS I Class Project
// Pipelined RISC-V Core
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 01/15/2023 by Tobias Jauch (@tojauch)

/*
The goal of this task is to implement a 5-stage pipeline that features a subset of RV32I (all R-type and I-type instructions). 

    Instruction Memory:
        The CPU has an instruction memory (IMem) with 4096 words, each of 32 bits.
        The content of IMem is loaded from a binary file specified during the instantiation of the MultiCycleRV32Icore module.

    CPU Registers:
        The CPU has a program counter (PC) and a register file (regFile) with 32 registers, each holding a 32-bit value.
        Register x0 is hard-wired to zero.

    Microarchitectural Registers / Wires:
        Various signals are defined as either registers or wires depending on whether they need to be used in the same cycle or in a later cycle.

    Processor Stages:
        The FSM of the processor has five stages: fetch, decode, execute, memory, and writeback.
        All stages are active at the same time and process different instructions simultaneously.

        Fetch Stage:
            The instruction is fetched from the instruction memory based on the current value of the program counter (PC).

        Decode Stage:
            Instruction fields such as opcode, rd, funct3, and rs1 are extracted.
            For R-type instructions, additional fields like funct7 and rs2 are extracted.
            Control signals (isADD, isSUB, etc.) are set based on the opcode and funct3 values.
            Operands (operandA and operandB) are determined based on the instruction type.

        Execute Stage:
            Arithmetic and logic operations are performed based on the control signals and operands.
            The result is stored in the aluResult register.

        Memory Stage:
            No memory operations are implemented in this basic CPU.

        Writeback Stage:
            The result of the operation (writeBackData) is written back to the destination register (rd) in the register file.

    Check Result:
        The final result (writeBackData) is output to the io.check_res signal.
        The exception signal is also passed to the wrapper module. It indicates whether an invalid instruction has been encountered.
        In the fetch stage, a default value of 0 is assigned to io.check_res.
*/

package core_tile

import chisel3._
import chisel3.util._
import chisel3.util.experimental.loadMemoryFromFile
import Assignment02.{ALU, ALUOp}
import uopc._


class PipelinedRV32Icore (BinaryFile: String) extends Module {
  val io = IO(new Bundle {
    val check_res = Output(UInt(32.W))   // resultat de l'instruction terminee
    val exception = Output(Bool())       // 1 = cette instruction etait invalide
  })

  // Les 5 etages (logique combinatoire, plus le PC dans IF)
  val IF  = Module(new IF(BinaryFile))
  val ID  = Module(new ID)
  val EX  = Module(new EX)
  val MEM = Module(new MEM)   // vide pour l'instant : pas de load/store
  val WB  = Module(new WB)

  // Les registres de pipeline places apres chaque etage
  val IFBarrier  = Module(new IFBarrier)
  val IDBarrier  = Module(new IDBarrier)
  val EXBarrier  = Module(new EXBarrier)
  val MEMBarrier = Module(new MEMBarrier)
  val WBBarrier  = Module(new WBBarrier)

  // Banc de registres : lu par ID, ecrit par WB
  val regFile = Module(new regFile)

  // IF -> ID
  IFBarrier.io.inInstr := IF.io.instr
  ID.io.instr          := IFBarrier.io.outInstr

  // ID <-> banc de registres (2 ports de lecture)
  regFile.io.req_1    := ID.io.regFileReq_A
  ID.io.regFileResp_A := regFile.io.resp_1
  regFile.io.req_2    := ID.io.regFileReq_B
  ID.io.regFileResp_B := regFile.io.resp_2

  // ID -> EX
  IDBarrier.io.inUOP         := ID.io.uop
  IDBarrier.io.inRD          := ID.io.rd
  IDBarrier.io.inOperandA    := ID.io.operandA
  IDBarrier.io.inOperandB    := ID.io.operandB
  IDBarrier.io.inXcptInvalid := ID.io.XcptInvalid
  EX.io.uop                  := IDBarrier.io.outUOP
  EX.io.operandA             := IDBarrier.io.outOperandA
  EX.io.operandB             := IDBarrier.io.outOperandB
  EX.io.inXcptInvalid        := IDBarrier.io.outXcptInvalid

  // EX -> MEM (rd ne passe pas par l'ALU, il va directement a la barriere suivante)
  EXBarrier.io.inAluResult   := EX.io.aluResult
  EXBarrier.io.inRD          := IDBarrier.io.outRD
  EXBarrier.io.inXcptInvalid := EX.io.exception

  // MEM -> WB (l'etage MEM est vide, donc on relie les deux barrieres directement)
  MEMBarrier.io.inAluResult := EXBarrier.io.outAluResult
  MEMBarrier.io.inRD        := EXBarrier.io.outRD
  MEMBarrier.io.inException := EXBarrier.io.outXcptInvalid
  WB.io.aluResult           := MEMBarrier.io.outAluResult
  WB.io.rd                  := MEMBarrier.io.outRD

  // WB -> banc de registres (port d'ecriture)
  regFile.io.req_3 := WB.io.regFileReq

  // WB -> sorties du coeur
  WBBarrier.io.inCheckRes    := WB.io.check_res
  WBBarrier.io.inXcptInvalid := MEMBarrier.io.outException
  io.check_res               := WBBarrier.io.outCheckRes
  io.exception               := WBBarrier.io.outXcptInvalid 

}
