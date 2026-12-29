// ADS I Class Project
// Pipelined RISC-V Core - Register File
//
// Chair of Electronic Design Automation, RPTU in Kaiserslautern
// File created on 01/09/2026 by Tobias Jauch (@tojauch)

package core_tile

import chisel3._

/*
Register File Module: 32x32-bit dual-read single-write register file

Memory:
    regFile: Register file according to the RISC-V 32I specification

Ports:
    req_1, resp_1: first read port
        req_1.addr: read address for register x[0-31]
        resp_1.data: register data output
    req_2, resp_2: second read port
        req_2.addr: read address for register x[0-31]
        resp_2.data: register data output
    req_3: write port
        req_3.addr: write destination address
        req_3.data: data to write
        req_3.wr_en: write enable signal

Functionality:
    Two read ports allow simultaneous reading of two operands
    Synchronous write updates register if wr_en is asserted
*/

// -----------------------------------------
// Register File
// -----------------------------------------

class regFileReadReq extends Bundle {
    val addr = UInt(5.W)      // numero du registre a lire (0 a 31, donc 5 bits)
}

class regFileReadResp extends Bundle {
    val data = UInt(32.W)     // valeur lue
}

class regFileWriteReq extends Bundle {
    val addr  = UInt(5.W)     // numero du registre a ecrire
    val data  = UInt(32.W)    // valeur a ecrire
    val wr_en = Bool()        // 1 = ecrire, 0 = ne rien faire
}

class regFile extends Module {
  val io = IO(new Bundle {
    val req_1  = Input(new regFileReadReq)     // port de lecture 1 (rs1)
    val resp_1 = Output(new regFileReadResp)
    val req_2  = Input(new regFileReadReq)     // port de lecture 2 (rs2)
    val resp_2 = Output(new regFileReadResp)
    val req_3  = Input(new regFileWriteReq)    // port d'ecriture (rd)
  })

  // 32 registres de 32 bits, tous a 0 apres le reset
  val regFile = RegInit(VecInit(Seq.fill(32)(0.U(32.W))))

  // Ecriture synchrone : la valeur est prise au front montant de l'horloge.
  // x0 doit toujours valoir 0, donc on ignore les ecritures vers l'adresse 0.
  when(io.req_3.wr_en && io.req_3.addr =/= 0.U) {
    regFile(io.req_3.addr) := io.req_3.data
  }

  // Lecture combinatoire : la valeur sort dans le meme cycle que l'adresse.
  // Si on lit et ecrit le meme registre dans le meme cycle, on lit encore
  // l'ANCIENNE valeur. C'est pourquoi il faut 3 NOP entre une instruction
  // qui ecrit un registre et une instruction qui le lit.
  io.resp_1.data := regFile(io.req_1.addr)
  io.resp_2.data := regFile(io.req_2.addr) 

}
