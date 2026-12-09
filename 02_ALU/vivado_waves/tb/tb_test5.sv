// ADS I - Assignment 02, tache 2.4 : banc de test Vivado qui rejoue le test 5
// de sint_divider_tb.scala, pour visualiser la waveform dans Vivado (xsim).
// CE QUE FAIT CE TEST
//   On charge 0x1234 dans le registre du diviseur (io_load = 1). Apres un
//   front d'horloge, io_dataOut doit valoir 0x12340000 (b dans la moitie haute).
// CHRONOLOGIE DANS LA WAVEFORM (horloge de 10 ns, fronts montants a 5, 15, 25 ns...)
//   0 - 6 ns  : reset = 1, le registre est mis a 0.
//   6 ns      : reset = 0, io_load = 1, io_dataLoad = 0x1234.
//   15 ns     : front montant -> le registre se charge. C'EST LE MOMENT A REGARDER.
//   16 ns     : verification (message TEST 5 PASS/FAIL dans la console).
//   version bug : io_dataOut = 0x00001234 (charge en bas)  -> FAIL
//   version fix : io_dataOut = 0x12340000 (charge en haut) -> PASS
`timescale 1ns/1ps
module tb_test5;
  reg clock = 0;
  reg reset = 1;                     // reset du module (actif a 1) pendant le 1er cycle
  always #5 clock = ~clock;          // horloge 100 MHz (periode 10 ns)
  task step(input integer n);        // equivalent de dut.clock.step(n)
    repeat (n) @(posedge clock);
    #1;
  endtask
  reg         io_load = 0;
  reg  [15:0] io_dataLoad = 0;
  wire [31:0] io_dataOut;
  DivisorRegister dut(.clock(clock), .reset(reset), .io_load(io_load),
                      .io_dataLoad(io_dataLoad), .io_dataOut(io_dataOut));
  initial begin
    step(1); reset = 0;              // 1 cycle de reset, comme chiseltest
    io_load = 1; io_dataLoad = 16'h1234;
    step(1);
    if (io_dataOut === 32'h12340000) $display("TEST 5 PASS : io_dataOut = 0x%h", io_dataOut);
    else $display("TEST 5 FAIL : io_dataOut = 0x%h, attendu 0x12340000", io_dataOut);
    step(2); $finish;
  end
endmodule
