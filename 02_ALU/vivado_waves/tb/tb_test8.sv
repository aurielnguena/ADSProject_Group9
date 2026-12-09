// ADS I - Assignment 02, tache 2.4 : banc de test Vivado qui rejoue le test 8
// de sint_divider_tb.scala, pour visualiser la waveform dans Vivado (xsim).
// CE QUE FAIT CE TEST
//   On redemarre le controleur (io_rst = 1), puis on compte les cycles.
//   io_valid doit rester a 0 pendant 17 cycles et passer a 1 au 18e :
//   1 cycle de chargement + 17 etapes de soustraction.
// CHRONOLOGIE DANS LA WAVEFORM (fronts montants a 5, 15, 25 ns...)
//   6 ns      : reset = 0, io_rst = 1, io_a = 0, io_b = 1.
//   5-15 ns   : le compteur dut/iteration vaut 0 (reset, puis io_rst).
//   16 ns     : io_rst = 0.
//   25 ns     : iteration = 1, puis +1 a chaque front (35 ns : 2, 45 ns : 3, ...).
//   185 ns    : iteration = 17. version bug : io_valid monte ICI -> FAIL (trop tot).
//   195 ns    : version fix : iteration = 18 et io_valid = 1 -> PASS.
//   Astuce : afficher dut/iteration en "Unsigned Decimal" pour compter facilement.
`timescale 1ns/1ps
module tb_test8;
  reg clock = 0;
  reg reset = 1;                     // reset du module (actif a 1) pendant le 1er cycle
  always #5 clock = ~clock;          // horloge 100 MHz (periode 10 ns)
  task step(input integer n);        // equivalent de dut.clock.step(n)
    repeat (n) @(posedge clock);
    #1;
  endtask
  reg  [15:0] io_a = 0;
  reg  [15:0] io_b = 0;
  reg         io_rst = 0;
  wire [15:0] io_q, io_r;
  wire        io_valid;
  Controller dut(.clock(clock), .reset(reset), .io_a(io_a), .io_b(io_b), .io_rst(io_rst),
                 .io_q(io_q), .io_r(io_r), .io_valid(io_valid));
  initial begin
    step(1); reset = 0;
    io_a = 0; io_b = 1; io_rst = 1;
    step(1);
    io_rst = 0;
    step(17);
    if (io_valid === 1'b0) $display("TEST 8 PASS (partie 1) : io_valid = 0 apres 17 cycles");
    else $display("TEST 8 FAIL : io_valid = 1 apres 17 cycles, attendu 0 (un cycle trop tot)");
    step(1);
    if (io_valid === 1'b1) $display("TEST 8 PASS (partie 2) : io_valid = 1 apres 18 cycles");
    else $display("TEST 8 FAIL : io_valid = 0 apres 18 cycles, attendu 1");
    step(2); $finish;
  end
endmodule
