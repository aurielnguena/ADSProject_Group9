# ADS I - Assignment 02, tache 2.4 : afficher la waveform d'un test du diviseur dans Vivado
#
# Utilisation dans la console Tcl de Vivado :
#   cd C:/ads/vivado_waves
#   set test 5          ;# 5, 6, 7 ou 8
#   set version bug     ;# bug = code d'origine (avec l'erreur), fix = code corrige
#   source ./sim_wave.tcl
#
# Le script compile le banc de test + le Verilog du module, puis ouvre
# la fenetre de simulation (xsim) avec les signaux deja affiches.

if {![info exists test]}    { set test 5 }
if {![info exists version]} { set version bug }
array set module {5 DivisorRegister 6 QuotientRegister 7 RemainderRegister 8 Controller}
if {![info exists module($test)]} { error "test doit valoir 5, 6, 7 ou 8" }
if {$version ne "bug" && $version ne "fix"} { error "version doit valoir bug ou fix" }

set root [file dirname [file normalize [info script]]]
set dir  [file join $root build test${test}_$version]
file mkdir $dir
cd $dir

# Commandes executees par xsim une fois la fenetre ouverte
set f [open wave.tcl w]
puts $f "add_wave /tb_test$test"
puts $f "add_wave /tb_test$test/dut"
puts $f "run all"
close $f

puts "Compilation du test $test ($version) ..."
if {[catch {exec xvlog -sv ../../tb/tb_test$test.sv ../../rtl_$version/$module($test).v} msg]} { puts $msg }
if {[catch {exec xelab tb_test$test -debug typical -s snap_test$test} msg]} { puts $msg }
puts "Ouverture de la waveform ..."
exec xsim snap_test$test -gui -tclbatch wave.tcl &
cd $root
