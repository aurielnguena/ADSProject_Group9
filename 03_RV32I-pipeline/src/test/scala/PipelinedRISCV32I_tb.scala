// ADS I Class Project
// Pipelined RISC-V Core
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 01/15/2023 by Tobias Jauch (@tojauch)

package PipelinedRV32I_Tester

import chisel3._
import chiseltest._
import PipelinedRV32I._
import org.scalatest.flatspec.AnyFlatSpec

class PipelinedRISCV32ITest extends AnyFlatSpec with ChiselScalatestTester {

"RV32I_BasicTester" should "work" in {
    test(new PipelinedRV32I("src/test/programs/BinaryFile_pipelined")).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

      dut.clock.setTimeout(0)
      dut.clock.step(5)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(4.U)     // ADDI x1, x0, 4
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(5.U)     // ADDI x2, x0, 5
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(9.U)     // ADD x3, x1, x2
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(2047.U)  // ADDI x4, x0, 2047
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(16.U)    // ADDI x5, x0, 16
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(2031.U)  // SUB x6, x4, x5
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(2022.U)  // XOR x7, x6, x3
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(2047.U)  // OR x8, x6, x5
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // AND x9, x6, x5
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // ADDI x0, x0, 0
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(64704.U) // SLL x10, x7, x2
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(63.U)    // SRL x11, x7, x2
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(63.U)    // SRA x12, x7, x2
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // SLT x13, x4, x4
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // SLT x13, x4, x5
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(1.U)     // SLT x13, x5, x4
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // SLTU x13, x4, x4
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(0.U)     // SLTU x13, x4, x5
      dut.io.exception.expect(false.B)
      dut.clock.step(1)
      dut.io.result.expect(1.U)     // SLTU x13, x5, x4
      dut.io.exception.expect(false.B)

      // ------------------------------------------------------------------
      // Task 3.3 : cas de test ajoutes
      // Une instruction par cycle sort du pipeline. check() avance d'un
      // cycle, puis compare le resultat et l'exception.
      // ------------------------------------------------------------------
      def check(result: UInt, exception: Bool): Unit = {
        dut.clock.step(1)
        dut.io.result.expect(result)
        dut.io.exception.expect(exception)
      }

      // Preparation : valeurs limites. Le premier resultat est l'ancienne derniere ligne du fichier fourni
      check("hffffffff".U,    false.B) // ADDI x14, x0, -1
      check(1.U,              false.B) // ADDI x17, x0, 1
      check("hfffff800".U,    false.B) // ADDI x18, x0, -2048
      check(33.U,             false.B) // ADDI x19, x0, 33
      check("h7fffffff".U,    false.B) // SRLI x16, x14, 1
      check("h80000000".U,    false.B) // SLLI x15, x17, 31
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0

      // ADD / SUB : depassement, le resultat fait le tour (modulo 2^32)
      check(0.U,              false.B) // ADD x20, x14, x17
      check("hffffffff".U,    false.B) // SUB x21, x0, x17
      check("h80000000".U,    false.B) // ADD x22, x16, x17
      check("h7fffffff".U,    false.B) // SUB x23, x15, x17

      // SLT (signe) et SLTU (non signe) donnent des resultats differents pour un nombre negatif
      check(1.U,              false.B) // SLT x24, x14, x17
      check(0.U,              false.B) // SLTU x24, x14, x17
      check(1.U,              false.B) // SLT x24, x15, x16
      check(0.U,              false.B) // SLTU x24, x15, x16

      // Decalages par registre : x19 = 33, seuls les 5 bits de poids faible comptent, donc decalage de 1
      check(2.U,              false.B) // SLL x25, x17, x19
      check("h40000000".U,    false.B) // SRL x25, x15, x19
      check("hc0000000".U,    false.B) // SRA x25, x15, x19

      // Decalage de 0 : la valeur ne change pas
      check("hffffffff".U,    false.B) // SLL x25, x14, x0
      check("h80000000".U,    false.B) // SRL x25, x15, x0
      check("h80000000".U,    false.B) // SRA x25, x15, x0

      // SLTI / SLTIU : l'immediat est etendu avec son signe, meme pour SLTIU (-1 = 0xFFFFFFFF)
      check(1.U,              false.B) // SLTI x26, x14, 0
      check(0.U,              false.B) // SLTIU x26, x14, 0
      check(0.U,              false.B) // SLTI x26, x17, -1
      check(1.U,              false.B) // SLTIU x26, x17, -1
      check(0.U,              false.B) // SLTI x26, x17, 1
      check(1.U,              false.B) // SLTIU x26, x0, 1

      // XORI / ORI / ANDI avec immediat positif et negatif
      check(682.U,            false.B) // XORI x27, x4, 1365
      check(0.U,              false.B) // XORI x27, x14, -1
      check(1365.U,           false.B) // ORI x27, x17, 1364
      check("hfffff801".U,    false.B) // ORI x27, x17, -2048
      check(2032.U,           false.B) // ANDI x27, x14, 2032
      check("hfffff800".U,    false.B) // ANDI x27, x14, -2048

      // SLLI / SRLI / SRAI : decalages 0, 4 et 31, nombre negatif et positif
      check("hffffffff".U,    false.B) // SLLI x28, x14, 0
      check("h80000000".U,    false.B) // SLLI x28, x14, 31
      check("h08000000".U,    false.B) // SRLI x28, x15, 4
      check(1.U,              false.B) // SRLI x28, x14, 31
      check("hf8000000".U,    false.B) // SRAI x28, x15, 4
      check("hffffffff".U,    false.B) // SRAI x28, x15, 31
      check("h07ffffff".U,    false.B) // SRAI x28, x16, 4

      // Ecriture dans x0 : la sortie montre le resultat de l'ALU (5), mais x0 reste 0
      check(5.U,              false.B) // ADDI x0, x0, 5
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADD x29, x0, x0

      // Meme registre comme source et destination, puis relecture
      check(2.U,              false.B) // ADD x17, x17, x17
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(2.U,              false.B) // ADD x30, x17, x0

      // Deux ecritures de suite dans x10 : la derniere gagne (WAW). Puis lire x10 avant de le reecrire (WAR)
      check(1.U,              false.B) // ADDI x10, x0, 1
      check(2.U,              false.B) // ADDI x10, x0, 2
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(2.U,              false.B) // ADD x11, x10, x0
      check(7.U,              false.B) // ADDI x10, x0, 7
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(9.U,              false.B) // ADD x12, x10, x11

      // Dernier registre x31
      check("hfffffaab".U,    false.B) // ADDI x31, x0, -1365
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check("hfffffaab".U,    false.B) // ADD x13, x31, x0

      // Instructions invalides : exception = 1, et x3 (= 123) ne doit pas changer
      check(123.U,            false.B) // ADDI x3, x0, 123
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              true.B)  // DIV x3, x2, x1 (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // LW x3, 0(x0) (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // LUI x3, 1 (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // BEQ x0, x0, 8 (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // SLL x3, x1, x2 avec funct7 = 0100000 (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // SLLI x3, x1, 1 avec funct7 = 0000001 (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // SRLI x3, x1, 2 avec funct7 = 0000001 (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // mot vide (NOT IMPLEMENTED!)
      check(0.U,              true.B)  // mot rempli de 1 (NOT IMPLEMENTED!)

      // Apres une instruction invalide, le coeur continue normalement
      check(123.U,            false.B) // ADD x13, x3, x0
      check(42.U,             false.B) // ADDI x13, x0, 42

      dut.clock.step(1)
    }
  }

// Task 3.1, question 2 : ce programme n'a PAS assez de NOP entre les instructions.
// Le coeur n'a pas de hazard unit, il lit donc l'ancienne valeur des registres.
// Le test verifie ce comportement connu (resultats FAUX par rapport a RISC-V).
// Avec le forwarding de l'Assignment 04, ces valeurs devront etre corrigees.
"RV32I_HazardDemo" should "read old register values without hazard unit" in {
    test(new PipelinedRV32I("src/test/programs/BinaryFile_hazards")).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

      dut.clock.setTimeout(0)
      dut.clock.step(4)   // le premier resultat sort apres 5 cycles : 4 ici + 1 dans check()

      def check(result: UInt, exception: Bool): Unit = {
        dut.clock.step(1)
        dut.io.result.expect(result)
        dut.io.exception.expect(exception)
      }

      // Preparation : x1 = 10 et x2 = 20
      check(10.U,             false.B) // ADDI x1, x0, 10
      check(20.U,             false.B) // ADDI x2, x0, 20
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0

      // RAW sur rs1 : x1 passe a 11, on le lit 1, 2, 3 puis 4 instructions plus tard
      check(11.U,             false.B) // ADDI x1, x0, 11
      check(10.U,             false.B) // ADD x3, x1, x0   -> FAUX a cause du hazard, le bon resultat serait 11
      check(10.U,             false.B) // ADD x4, x1, x0   -> FAUX a cause du hazard, le bon resultat serait 11
      check(10.U,             false.B) // ADD x5, x1, x0   -> FAUX a cause du hazard, le bon resultat serait 11
      check(11.U,             false.B) // ADD x6, x1, x0

      // RAW sur rs2 : x2 passe a 21, on le lit tout de suite
      check(21.U,             false.B) // ADDI x2, x0, 21
      check(20.U,             false.B) // ADD x7, x0, x2   -> FAUX a cause du hazard, le bon resultat serait 21
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0

      // Chaine : x8 = 1, puis x8 + 1, puis x8 + 1
      check(1.U,              false.B) // ADDI x8, x0, 1
      check(1.U,              false.B) // ADDI x8, x8, 1   -> FAUX a cause du hazard, le bon resultat serait 2
      check(1.U,              false.B) // ADDI x8, x8, 1   -> FAUX a cause du hazard, le bon resultat serait 3
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(0.U,              false.B) // ADDI x0, x0, 0
      check(1.U,              false.B) // ADD x9, x8, x0   -> FAUX a cause du hazard, le bon resultat serait 3
    }
  }
}
