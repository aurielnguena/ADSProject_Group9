// ADS I - Assignment 02, tache 2.4 : banc de test Vivado qui rejoue le test 7
// de sint_divider_tb.scala, pour visualiser la waveform dans Vivado (xsim).
// CE QUE FAIT CE TEST
//   Le registre du reste a deux entrees : io_dataWrite (123) et io_dataIn (456).
//   Avec io_write = 1, il doit prendre io_dataWrite, donc 123.
// CHRONOLOGIE DANS LA WAVEFORM (fronts montants a 5, 15, 25 ns...)
//   6 ns      : reset = 0, io_write = 1, io_dataWrite = 123 (0x7B), io_dataIn = 456 (0x1C8).
//   15 ns     : front montant -> le registre choisit une des deux entrees.
//   version fix : io_dataOut = 123 (0x7B)  -> PASS
//   version bug : io_dataOut = 456 (0x1C8) -> FAIL (les deux entrees du multiplexeur
//                 sont inversees).
`timescale 1ns/1ps
module tb_test7;
  reg clock = 0;
  reg reset = 1;                     // reset du module (actif a 1) pendant le 1er cycle
  always #5 clock = ~clock;          // horloge 100 MHz (periode 10 ns)
  task step(input integer n);        // equivalent de dut.clock.step(n)
    repeat (n) @(posedge clock);
    #1;
  endtask
  reg         io_write = 0;
  reg  [31:0] io_dataWrite = 0;
  reg  [31:0] io_dataIn = 0;
  wire [31:0] io_dataOut;
  RemainderRegister dut(.clock(clock), .reset(reset), .io_write(io_write),
                        .io_dataWrite(io_dataWrite), .io_dataIn(io_dataIn), .io_dataOut(io_dataOut));
  initial begin
    step(1); reset = 0;
    io_write = 1; io_dataWrite = 123; io_dataIn = 456;
    step(1);
    if (io_dataOut === 32'd123) $display("TEST 7 PASS : io_dataOut = %0d", io_dataOut);
    else $display("TEST 7 FAIL : io_dataOut = %0d, attendu 123", io_dataOut);
    step(2); $finish;
  end
endmodule
