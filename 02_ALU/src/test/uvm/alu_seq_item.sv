// ADS I Class Project
// Assignment 02: Arithmetic Logic Unit and UVM Testbench
//
// Chair of Electronic Design Automation, RPTU University Kaiserslautern-Landau
// File created on 09/21/2025 by Tharindu Samarakoon (gug75kex@rptu.de)
// File updated on 10/31/2025 by Tobias Jauch (tobias.jauch@rptu.de)

`include "uvm_macros.svh"
import uvm_pkg::*;
import alu_tb_config_pkg::*;

// ---------------------------------------------------------------------------
// alu_seq_item : UNE transaction pour l'ALU = un "cas de test".
// Elle contient les deux operandes, l'operation et le resultat.
// "rand" veut dire que UVM tire la valeur au hasard quand la sequence
// appelle item.randomize() : c'est le test "aleatoire contraint".
// Chemin d'une transaction dans le banc UVM :
//   sequence (cree l'item) -> driver (le met sur les fils de l'ALU)
//   -> monitor (relit entrees + sortie) -> scoreboard (compare au calcul attendu)
// Dans la waveform UVM, chaque transaction dure un cycle d'horloge :
// operandA / operandB / operation changent au front montant, et aluResult
// suit immediatement (ALU combinatoire).
// ---------------------------------------------------------------------------
class alu_seq_item extends uvm_sequence_item;

    // Champs de la transaction : entrees aleatoires + resultat.
    // aluResult n'est pas "rand" : ce n'est pas une entree, le monitor y
    // recopie la sortie lue sur l'ALU.
    rand bit [DATA_WIDTH-1:0] operandA;
    rand bit [DATA_WIDTH-1:0] operandB;
    rand ALUOp                operation;
    bit      [DATA_WIDTH-1:0] aluResult;

    // Enregistrement dans la "factory" UVM (permet type_id::create) et
    // creation automatique des fonctions print, copy et compare pour
    // chaque champ (uvm_field_int pour les nombres, uvm_field_enum pour l'enum).
    `uvm_object_utils_begin(alu_seq_item)
        `uvm_field_int(operandA, UVM_DEFAULT)
        `uvm_field_int(operandB, UVM_DEFAULT)
        `uvm_field_enum(ALUOp, operation, UVM_DEFAULT)
        `uvm_field_int(aluResult, UVM_DEFAULT)
    `uvm_object_utils_end

    // Contrainte : le hasard ne choisit que des operations valides
    // (jamais un code inconnu).
    constraint aluOp_constraint {
        operation inside {ADD, SUB, AND, OR, XOR, SLL, SRL, SRA, SLT, SLTU, PASSB};
    }

    // convert2str : renvoie la transaction sous forme de texte (pour les messages).
    virtual function string convert2str();
        return $sformatf("operandA: 0x%0x, operandB: 0x%0x, operation: %0p, aluResult: 0x%0x", operandA, operandB, operation, aluResult);
    endfunction

    // new : constructeur, cree l'objet avec son nom.
    function new(string name = "alu_seq_item"); 
        super.new(name);
    endfunction   

endclass
