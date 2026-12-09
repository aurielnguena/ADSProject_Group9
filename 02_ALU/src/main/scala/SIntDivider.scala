package divider

import chisel3._

// ===========================================================================
// SIntDivider : division de deux nombres SIGNES sur 16 bits (a / b).
// Idee : on ne sait diviser que des nombres positifs (UIntDivider), donc
//   1) on prend la valeur absolue de a et de b       (ToUnsigned)
//   2) on divise les valeurs absolues                 (UIntDivider)
//   3) on calcule le signe du quotient et du reste    (SignCalc)
//   4) on remet le bon signe sur q et r               (ToSigned)
// Exemple : -17 / 5  ->  17 / 5 = 3 reste 2  ->  q = -3, r = -2
// Le resultat est pret quand io.valid passe a 1 (18 cycles apres le debut).
// ===========================================================================
class SIntDivider extends Module {
  val io = IO(new Bundle {
    val a = Input(SInt(16.W))      // dividende (signe)
    val b = Input(SInt(16.W))      // diviseur (signe)
    val rst = Input(Bool())        // 1 = recommencer le calcul depuis le debut
    val q = Output(SInt(16.W))     // quotient
    val r = Output(SInt(16.W))     // reste
    val valid = Output(Bool())     // 1 = q et r sont prets
  })

  // Les sous-modules (blocs de la figure 1 de l'enonce)
  val uIntDivider = Module(new UIntDivider)
  val signCalc = Module(new SignCalc)
  val toUnsigned_a = Module(new ToUnsigned)
  val toUnsigned_b = Module(new ToUnsigned)
  val toSigned_q = Module(new ToSigned)
  val toSigned_r = Module(new ToSigned)

  // Cablage : a et b -> valeurs absolues -> diviseur non signe
  uIntDivider.io.rst := io.rst
  toUnsigned_a.io.valueIn := io.a
  toUnsigned_b.io.valueIn := io.b
  uIntDivider.io.a := toUnsigned_a.io.valueOut
  uIntDivider.io.b := toUnsigned_b.io.valueOut
  // Calcul des signes a partir des entrees d'origine
  signCalc.io.a := io.a
  signCalc.io.b := io.b
  // Resultats non signes -> on remet le signe -> sorties
  toSigned_q.io.valueIn := uIntDivider.io.q
  toSigned_q.io.sign := signCalc.io.q_sign
  toSigned_r.io.valueIn := uIntDivider.io.r
  toSigned_r.io.sign := signCalc.io.r_sign
  io.q := toSigned_q.io.valueOut
  io.r := toSigned_r.io.valueOut
  io.valid := uIntDivider.io.valid
}

// ---------------------------------------------------------------------------
// SignCalc : decide si le quotient et le reste sont negatifs.
// Le bit 15 d'un nombre signe 16 bits est son signe (1 = negatif).
//  - Quotient negatif si a et b ont des signes DIFFERENTS -> OU exclusif.
//    (-8 / -2 = +4 : deux negatifs donnent un positif)
//  - Le reste a toujours le signe du dividende a (-8 = 2 * (-4) + 0,
//    -17 = 5 * (-3) + (-2)).
// ---------------------------------------------------------------------------
class SignCalc extends Module {
  val io = IO(new Bundle {
    val a = Input(SInt(16.W))
    val b = Input(SInt(16.W))
    val q_sign = Output(Bool())    // 1 = quotient negatif
    val r_sign = Output(Bool())    // 1 = reste negatif
  })

  io.q_sign := io.a(15) ^ io.b(15)   // FIX: negatif seulement si les signes different (XOR)
  io.r_sign := io.a(15)              // FIX: le reste prend le signe du dividende a
}

// ---------------------------------------------------------------------------
// ToUnsigned : valeur absolue d'un nombre signe 16 bits.
// En complement a deux, -x = (inverser tous les bits) + 1.
// Exemple : -5 = 0xFFFB -> inverse 0x0004 -> +1 -> 0x0005 = 5.
// ---------------------------------------------------------------------------
class ToUnsigned extends Module {
  val io = IO(new Bundle {
    val valueIn = Input(SInt(16.W))
    val valueOut = Output(UInt(16.W))
  })

  when(io.valueIn(15)) {     // nombre negatif : on le rend positif
    io.valueOut := (~io.valueIn).asUInt + 1.U   // FIX: complement a deux = inverser + 1
  }.otherwise {              // nombre positif : on le garde tel quel
    io.valueOut := io.valueIn.asUInt
  }
}

// ---------------------------------------------------------------------------
// ToSigned : remet un signe sur un resultat positif.
// sign = 1 -> on sort -valueIn (inverser + 1), sign = 0 -> on sort valueIn.
// Exemple : valueIn = 10, sign = 1 -> -10.
// ---------------------------------------------------------------------------
class ToSigned extends Module {
  val io = IO(new Bundle {
    val valueIn = Input(UInt(16.W))
    val sign = Input(Bool())
    val valueOut = Output(SInt(16.W))
  })

  when(io.sign) {   // FIX: negation quand sign = 1 (et non sign = 0)
    io.valueOut := (~io.valueIn + 1.U).asSInt
  }.otherwise {
    io.valueOut := io.valueIn.asSInt
  }
}
