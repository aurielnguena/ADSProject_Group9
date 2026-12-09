# ADS I - Assignment 02 : lancer le banc de test UVM de l'ALU dans Vivado (xsim)
# Meme commandes que alu_sim.tcl, mais affiche les erreurs et le resume du scoreboard.
#
# Dans la console Tcl de Vivado :
#   cd C:/ads/02_ALU
#   source ./alu_sim_fr.tcl
# Pour voir aussi la waveform de l'ALU dans Vivado :
#   set gui 1
#   source ./alu_sim_fr.tcl

if {![info exists gui]} { set gui 0 }
set root [file dirname [file normalize [info script]]]
if {![file exists [file join $root generated-src ALU.v]]} {
    error "generated-src/ALU.v introuvable : lance d'abord 'sbt run' dans 02_ALU, puis recopie le dossier."
}
cd $root
file mkdir build
cd build

proc etape {nom cmd} {
    puts "=== $nom ..."
    if {[catch {exec {*}$cmd} out]} {
        puts $out
        puts "!!! $nom : la commande a signale une erreur (voir les lignes ci-dessus)."
        return 0
    }
    return 1
}

set ok [etape "xvlog (compilation SystemVerilog + UVM)" \
    {xvlog -sv -f ../src/test/uvm/compile_list.f -L uvm -define SIM_TIMEOUT=50000}]
if {$ok} {
    set ok [etape "xelab (elaboration)" \
        {xelab alu_tb -relax -L uvm -s top -timescale 1ns/1ps -debug typical}]
}
if {$ok && $gui} {
    set f [open wave_uvm.tcl w]
    puts $f "add_wave /alu_tb/dut"
    puts $f "run all"
    close $f
    puts "=== Ouverture de la fenetre de simulation (le resume s'affiche dans sa console Tcl) ..."
    exec xsim top -gui -testplusarg UVM_TESTNAME=alu_test -testplusarg UVM_VERBOSITY=UVM_MEDIUM -tclbatch wave_uvm.tcl &
} elseif {$ok} {
    etape "xsim (simulation UVM)" \
        {xsim top -testplusarg UVM_TESTNAME=alu_test -testplusarg UVM_VERBOSITY=UVM_MEDIUM -runall -log xsim.log}
    puts "=== Resultat (extrait de build/xsim.log) :"
    if {[file exists xsim.log]} {
        set f [open xsim.log r]
        foreach line [split [read $f] "\n"] {
            if {[string match "*Scoreboard summary*" $line] || [string match "UVM_ERROR :*" $line] \
                || [string match "UVM_FATAL :*" $line] || [string match "*SCOREBOARD_FAIL*" $line]} {
                puts $line
            }
        }
        close $f
    }
}
cd $root
