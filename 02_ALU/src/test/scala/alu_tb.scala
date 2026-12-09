// ADS I Class Project
// Pipelined RISC-V Core with Hazard Detection and Resolution
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 10/31/2025 by Tobias Jauch (tobias.jauch@rptu.de)

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

import Assignment02._

// ---------------------------------------------------------------------------
// Comment marchent ces tests (chiseltest) :
//  - test(new ALU) cree une ALU simulee appelee "dut" (Device Under Test).
//  - poke(x)   : on met la valeur x sur une entree.
//  - expect(y) : on verifie que la sortie vaut y ; sinon le test echoue et
//                sbt affiche la valeur obtenue et la valeur attendue.
//  - clock.step(1) : on avance d'un cycle d'horloge.
//  - WriteVcdAnnotation : enregistre une waveform (fichier .vcd) dans
//    test_run_dir/<nom du test>/ALU.vcd, qu'on peut ouvrir dans Surfer.
//
// Dans la waveform d'un test ALU : chaque appel a check() dure UN cycle.
// Pendant ce cycle on voit io_operandA, io_operandB, io_operation (un
// numero : 0 = ADD, 1 = SUB ... 10 = PASSB) et io_aluResult, qui doit
// valoir le resultat attendu. Le cas suivant commence au front d'horloge
// suivant. Mettre les signaux en hexadecimal pour lire facilement.
// ---------------------------------------------------------------------------

// check(dut, op, a, b, attendu) : met a et b sur les entrees, choisit
// l'operation op, verifie que aluResult == attendu, puis avance d'un cycle.
// Les valeurs sont des Long (0 .. 2^32-1) pour pouvoir ecrire 0xFFFFFFFFL
// (un Int Scala ne va que jusqu'a 2^31-1).
object ALUCheck {
  def check(dut: ALU, op: ALUOp.Type, a: Long, b: Long, expected: Long): Unit = {
    dut.io.operandA.poke(a.U(32.W))
    dut.io.operandB.poke(b.U(32.W))
    dut.io.operation.poke(op)
    dut.io.aluResult.expect(expected.U(32.W))
    dut.clock.step(1)
  }
}
import ALUCheck.check

// Test ADD : addition, y compris les depassements (le resultat fait le tour a 0).
class ALUAddTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Add_Tester" should "test ADD operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      dut.clock.setTimeout(0)   // pas de limite de duree pour ce test

      // Cas donne par le prof : 10 + 10 = 20 (ecrit "a la main" sans check()).
      dut.io.operandA.poke(10.U)
      dut.io.operandB.poke(10.U)
      dut.io.operation.poke(ALUOp.ADD)
      dut.io.aluResult.expect(20.U)
      dut.clock.step(1)

      check(dut, ALUOp.ADD, 0L, 0L, 0L)                          // zero
      check(dut, ALUOp.ADD, 0xFFFFFFFFL, 1L, 0L)                 // depassement -> 0
      check(dut, ALUOp.ADD, 0xFFFFFFFFL, 0xFFFFFFFFL, 0xFFFFFFFEL) // (-1) + (-1) = -2
      check(dut, ALUOp.ADD, 0x7FFFFFFFL, 1L, 0x80000000L)        // overflow signe
      check(dut, ALUOp.ADD, 0x80000000L, 0x80000000L, 0L)
      check(dut, ALUOp.ADD, 0x12345678L, 0x87654321L, 0x99999999L)
    }
  }
}

// Test SUB : soustraction, resultats negatifs (ecrits en complement a deux).
class ALUSubTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Sub_Tester" should "test SUB operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.SUB, 20L, 10L, 10L)
      check(dut, ALUOp.SUB, 0L, 0L, 0L)
      check(dut, ALUOp.SUB, 0L, 1L, 0xFFFFFFFFL)                 // 0 - 1 = -1
      check(dut, ALUOp.SUB, 10L, 20L, 0xFFFFFFF6L)               // resultat negatif
      check(dut, ALUOp.SUB, 0x80000000L, 1L, 0x7FFFFFFFL)        // underflow signe
      check(dut, ALUOp.SUB, 0xFFFFFFFFL, 0xFFFFFFFFL, 0L)
    }
  }
}

// Test AND : ET bit a bit (1 seulement si les deux bits valent 1).
class ALUAndTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_And_Tester" should "test AND operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.AND, 0xFFFFFFFFL, 0xFFFFFFFFL, 0xFFFFFFFFL)
      check(dut, ALUOp.AND, 0xFFFFFFFFL, 0L, 0L)
      check(dut, ALUOp.AND, 0xF0F0F0F0L, 0xFF00FF00L, 0xF000F000L)
      check(dut, ALUOp.AND, 0xAAAAAAAAL, 0x55555555L, 0L)
    }
  }
}

// Test OR : OU bit a bit (1 si au moins un des bits vaut 1).
class ALUOrTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Or_Tester" should "test OR operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.OR, 0L, 0L, 0L)
      check(dut, ALUOp.OR, 0xFFFFFFFFL, 0L, 0xFFFFFFFFL)
      check(dut, ALUOp.OR, 0xAAAAAAAAL, 0x55555555L, 0xFFFFFFFFL)
      check(dut, ALUOp.OR, 0xF0F0F0F0L, 0xFF00FF00L, 0xFFF0FFF0L)
    }
  }
}

// Test XOR : OU exclusif (1 si les deux bits sont differents).
class ALUXorTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Xor_Tester" should "test XOR operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.XOR, 0L, 0L, 0L)
      check(dut, ALUOp.XOR, 0xFFFFFFFFL, 0xFFFFFFFFL, 0L)
      check(dut, ALUOp.XOR, 0xFFFFFFFFL, 0L, 0xFFFFFFFFL)
      check(dut, ALUOp.XOR, 0xF0F0F0F0L, 0xFF00FF00L, 0x0FF00FF0L)
    }
  }
}

// Test SLL : decalage a gauche ; verifie que seuls les 5 bits bas de B comptent.
class ALUSllTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Sll_Tester" should "test SLL operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.SLL, 1L, 0L, 1L)                          // decalage de 0
      check(dut, ALUOp.SLL, 1L, 1L, 2L)
      check(dut, ALUOp.SLL, 1L, 31L, 0x80000000L)                // decalage max
      check(dut, ALUOp.SLL, 0xFFFFFFFFL, 4L, 0xFFFFFFF0L)
      check(dut, ALUOp.SLL, 1L, 32L, 1L)                         // seuls 5 bits : 32 -> 0
      check(dut, ALUOp.SLL, 1L, 0xFFFFFFE1L, 2L)                 // bits hauts ignores -> 1
    }
  }
}

// Test SRL : decalage a droite logique (des 0 entrent a gauche).
class ALUSrlTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Srl_Tester" should "test SRL operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.SRL, 0x80000000L, 0L, 0x80000000L)
      check(dut, ALUOp.SRL, 0x80000000L, 1L, 0x40000000L)        // remplit avec des 0
      check(dut, ALUOp.SRL, 0x80000000L, 31L, 1L)
      check(dut, ALUOp.SRL, 0xFFFFFFFFL, 4L, 0x0FFFFFFFL)
      check(dut, ALUOp.SRL, 0xFFFFFFFFL, 36L, 0x0FFFFFFFL)       // 36 & 31 = 4
    }
  }
}

// Test SRA : decalage a droite arithmetique (le bit de signe est recopie).
class ALUSraTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Sra_Tester" should "test SRA operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.SRA, 0x80000000L, 0L, 0x80000000L)
      check(dut, ALUOp.SRA, 0x80000000L, 1L, 0xC0000000L)        // remplit avec le bit de signe
      check(dut, ALUOp.SRA, 0x80000000L, 31L, 0xFFFFFFFFL)
      check(dut, ALUOp.SRA, 0x7FFFFFFFL, 31L, 0L)                // positif : remplit avec 0
      check(dut, ALUOp.SRA, 0xF0000000L, 4L, 0xFF000000L)
      check(dut, ALUOp.SRA, 0x80000000L, 33L, 0xC0000000L)       // 33 & 31 = 1
    }
  }
}

// Test SLT : comparaison signee, le resultat vaut 1 ou 0.
class ALUSltTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Slt_Tester" should "test SLT operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.SLT, 1L, 2L, 1L)
      check(dut, ALUOp.SLT, 2L, 1L, 0L)
      check(dut, ALUOp.SLT, 5L, 5L, 0L)                          // egalite
      check(dut, ALUOp.SLT, 0xFFFFFFFFL, 0L, 1L)                 // -1 < 0
      check(dut, ALUOp.SLT, 0L, 0xFFFFFFFFL, 0L)                 // 0 < -1 faux
      check(dut, ALUOp.SLT, 0x80000000L, 0x7FFFFFFFL, 1L)        // min < max
      check(dut, ALUOp.SLT, 0x7FFFFFFFL, 0x80000000L, 0L)
    }
  }
}

// Test SLTU : comparaison non signee (0xFFFFFFFF est le plus grand).
class ALUSltuTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_Sltu_Tester" should "test SLTU operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.SLTU, 1L, 2L, 1L)
      check(dut, ALUOp.SLTU, 2L, 1L, 0L)
      check(dut, ALUOp.SLTU, 5L, 5L, 0L)
      check(dut, ALUOp.SLTU, 0xFFFFFFFFL, 0L, 0L)                // 0xFFFFFFFF est le plus grand
      check(dut, ALUOp.SLTU, 0L, 0xFFFFFFFFL, 1L)
      check(dut, ALUOp.SLTU, 0x7FFFFFFFL, 0x80000000L, 1L)
    }
  }
}

// Test PASSB : la sortie recopie B et ignore A.
class ALUPassBTest extends AnyFlatSpec with ChiselScalatestTester {
  "ALU_PassB_Tester" should "test PASSB operation" in {
    test(new ALU).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>
      check(dut, ALUOp.PASSB, 0x12345678L, 0L, 0L)
      check(dut, ALUOp.PASSB, 0L, 0xFFFFFFFFL, 0xFFFFFFFFL)
      check(dut, ALUOp.PASSB, 0xDEADBEEFL, 0xCAFEBABEL, 0xCAFEBABEL)
    }
  }
}
