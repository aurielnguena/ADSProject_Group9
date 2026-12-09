// ADS I - Assignment 02, tache 2.4 : banc de test Vivado qui rejoue le test 6
// de sint_divider_tb.scala, pour visualiser la waveform dans Vivado (xsim).
// CE QUE FAIT CE TEST
//   On fait entrer un bit 1 (io_dataIn = 1) puis quinze bits 0 dans le
//   registre a decalage du quotient. Apres 16 fronts, le 1 doit etre tout a
//   gauche : io_dataOut = 0x8000.
// CHRONOLOGIE DANS LA WAVEFORM (fronts montants a 5, 15, 25 ns...)
//   6 ns      : reset = 0, io_dataIn = 1.
//   15 ns     : le 1 entre -> io_dataOut = 0x0001.
//   16 ns     : io_dataIn repasse a 0.
//   25 ... 155 ns : a chaque front la valeur double : 0x0002, 0x0004 ... 0x4000.
//   165 ns    : 16e front. version fix : 0x8000 -> PASS.
//               version bug : 0x0000 -> FAIL (le registre ne garde que 15 bits,
//               le 1 "tombe" au lieu d'arriver au bit 15).
`timescale 1ns/1ps
module tb_test6;
  reg clock = 0;
  reg reset = 1;                     // reset du module (actif a 1) pendant le 1er cycle
  always #5 clock = ~clock;          // horloge 100 MHz (periode 10 ns)
  task step(input integer n);        // equivalent de dut.clock.step(n)
    repeat (n) @(posedge clock);
    #1;
  endtask
  reg         io_dataIn = 0;
  wire [15:0] io_dataOut;
  QuotientRegister dut(.clock(clock), .reset(reset), .io_dataIn(io_dataIn), .io_dataOut(io_dataOut));
  initial begin
    step(1); reset = 0;
    io_dataIn = 1; step(1);
    io_dataIn = 0; step(15);
    if (io_dataOut === 16'h8000) $display("TEST 6 PASS : io_dataOut = 0x%h", io_dataOut);
    else $display("TEST 6 FAIL : io_dataOut = 0x%h, attendu 0x8000", io_dataOut);
    step(2); $finish;
  end
endmodule
