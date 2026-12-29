// ADS I Class Project
// Assignment 02: Arithmetic Logic Unit and UVM Testbench
//
// Chair of Electronic Design Automation, RPTU University Kaiserslautern-Landau
// File created on 09/21/2025 by Tharindu Samarakoon (gug75kex@rptu.de)
// File updated on 10/29/2025 by Tobias Jauch (tobias.jauch@rptu.de)

package Assignment02

import chisel3._
import chisel3.util._
import chisel3.experimental.ChiselEnum

// ---------------------------------------------------------------------------
// ALUOp : la liste des operations que l'ALU sait faire.
// Une ChiselEnum donne un numero a chaque nom, dans l'ordre :
//   ADD = 0, SUB = 1, AND = 2, OR = 3, XOR = 4, SLL = 5, SRL = 6,
//   SRA = 7, SLT = 8, SLTU = 9, PASSB = 10
// Il faut 4 bits pour coder 0..10, donc dans le Verilog genere le port
// io_operation fait 4 bits. Dans une waveform, on voit donc ces numeros
// (par ex. 1 = SUB). L'ordre doit etre le meme que l'enum ALUOp du banc
// UVM (src/test/uvm/alu_tb_config_pkg.sv), sinon UVM enverrait les
// mauvais codes.
// ---------------------------------------------------------------------------
object ALUOp extends ChiselEnum {
  val ADD, SUB, AND, OR, XOR, SLL, SRL, SRA, SLT, SLTU, PASSB = Value
}

// ---------------------------------------------------------------------------
// ALU : unite arithmetique et logique 32 bits pour un processeur RV32I.
// Elle est purement combinatoire : pas de registre, pas de memoire.
// Le resultat change donc tout de suite quand une entree change,
// sans attendre de front d'horloge (dans la waveform, aluResult bouge
// en meme temps que operandA / operandB / operation).
// ---------------------------------------------------------------------------
class ALU extends Module {

  // Entrees / sorties du module
  val io = IO(new Bundle {
    val operandA  = Input(UInt(32.W))   // premier operande (32 bits)
    val operandB  = Input(UInt(32.W))   // deuxieme operande (32 bits)
    val operation = Input(ALUOp())      // quelle operation faire (voir ALUOp)
    val aluResult = Output(UInt(32.W))  // resultat sur 32 bits
  })

  // Pour les decalages, RISC-V n'utilise que les 5 bits de poids faible de
  // operandB (valeurs 0 a 31). Exemple : decaler de 33 = decaler de 1.
  val shamt = io.operandB(4, 0)

  // Valeur par defaut : 0. Elle sert aussi si "operation" recoit un code
  // non prevu (11 a 15) : la sortie reste definie et vaut 0.
  io.aluResult := 0.U

  // switch / is : comme un "switch case" en C. Selon l'operation,
  // on choisit quel calcul envoyer sur aluResult.
  switch(io.operation) {
    // Addition. Le resultat garde 32 bits : un depassement "fait le tour"
    // (0xFFFFFFFF + 1 = 0), c'est le modulo 2^32 demande.
    is(ALUOp.ADD)   { io.aluResult := io.operandA + io.operandB }
    // Soustraction, aussi modulo 2^32 (0 - 1 = 0xFFFFFFFF = -1).
    is(ALUOp.SUB)   { io.aluResult := io.operandA - io.operandB }
    // ET, OU, OU exclusif bit a bit.
    is(ALUOp.AND)   { io.aluResult := io.operandA & io.operandB }
    is(ALUOp.OR)    { io.aluResult := io.operandA | io.operandB }
    is(ALUOp.XOR)   { io.aluResult := io.operandA ^ io.operandB }
    // Decalage a gauche : des 0 entrent a droite. Le decalage rend un
    // nombre plus large que 32 bits, donc on garde seulement les bits 31..0.
    is(ALUOp.SLL)   { io.aluResult := (io.operandA << shamt)(31, 0) }
    // Decalage logique a droite : des 0 entrent a gauche.
    is(ALUOp.SRL)   { io.aluResult := io.operandA >> shamt }
    // Decalage arithmetique a droite : on lit operandA comme un nombre
    // signe (asSInt), donc le bit de signe est recopie a gauche
    // (0x80000000 >> 1 = 0xC0000000). Puis on revient en UInt.
    is(ALUOp.SRA)   { io.aluResult := (io.operandA.asSInt >> shamt).asUInt }
    // "Set Less Than" signe : 1 si A < B en lisant les deux comme signes
    // (0xFFFFFFFF = -1 est plus petit que 0), sinon 0.
    is(ALUOp.SLT)   { io.aluResult := (io.operandA.asSInt < io.operandB.asSInt).asUInt }
    // Meme chose mais non signe (0xFFFFFFFF est alors le plus grand nombre).
    is(ALUOp.SLTU)  { io.aluResult := (io.operandA < io.operandB).asUInt }
    // PASSB : recopie simplement operandB (sert pour l'instruction LUI).
    is(ALUOp.PASSB) { io.aluResult := io.operandB }
  }
}
