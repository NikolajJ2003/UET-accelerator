// 128 bit Galoi's field multiplier (GFM) made with AI
import chisel3._
import chisel3.util._

class GFM extends Module {
  val io = IO(new Bundle {
    //connections to acclerator
    val start  = Input(Bool())
    val done   = Output(Bool())
    val x      = Input(UInt(128.W))
    val y      = Input(UInt(128.W))
    val result = Output(UInt(128.W))
  })
  //nist field definition
  val R = "hE1000000000000000000000000000000".U(128.W)

  //Galoi's field shifter
  def gfShift(v: UInt): UInt = { 
    val lsb     = v(0)
    val shifted = v >> 1
    Mux(lsb.asBool, shifted ^ R, shifted) //incase of overflow xor with field definition
  }

  // ---------- Registers ----------
  val z       = RegInit(0.U(128.W))
  val v       = RegInit(0.U(128.W))
  val yReg    = RegInit(0.U(128.W))
  val counter = RegInit(0.U(5.W))
  val tbl     = Reg(Vec(16, UInt(128.W)))

  val sIdle :: sCompute :: sDone :: Nil = Enum(3)
  val state = RegInit(sIdle)

  io.done   := false.B
  io.result := 0.U

  // Build the 16-entry table from the current v.
  // Nibble bits are ordered [127:124], so nibble bit 3 = y(127) is the
  // FIRST bit processed (maps to v0 = unshifted), nibble bit 0 = y(124)
  // is the LAST (maps to v3 = shifted 3 times).
  def buildTable(vIn: UInt): (Vec[UInt], UInt) = {
    val v0 = vIn
    val v1 = gfShift(v0)
    val v2 = gfShift(v1)
    val v3 = gfShift(v2)
    val vNext = gfShift(v3)   // v advanced 4 places for next nibble

    val t = Wire(Vec(16, UInt(128.W)))
    for (n <- 0 until 16) {
      // bit 3 of n -> v0 (first bit processed, no prior shifts)
      // bit 2 of n -> v1
      // bit 1 of n -> v2
      // bit 0 of n -> v3 (last bit processed, 3 shifts in)
      var entry = 0.U(128.W)
      if ((n & 8) != 0) entry = entry ^ v0
      if ((n & 4) != 0) entry = entry ^ v1
      if ((n & 2) != 0) entry = entry ^ v2
      if ((n & 1) != 0) entry = entry ^ v3
      t(n) := entry
    }
    (t, vNext)
  }

  switch(state) {

    is(sIdle) {
      when(io.start) {
        z       := 0.U
        v       := io.x
        yReg    := io.y
        counter := 0.U
        state   := sCompute
      }
    }

    // No separate precomp state needed — build table and consume nibble
    // in the same cycle (purely combinational table build).
    is(sCompute) {
      val nibble          = yReg(127, 124)
      val (t, vNext)      = buildTable(v)

      z       := z ^ t(nibble)
      yReg    := yReg << 4
      v       := vNext
      counter := counter + 1.U

      when(counter === 31.U) {
        state := sDone
      }
    }

    is(sDone) {
      io.result := z
      io.done   := true.B
      when(!io.start) {
        state := sIdle
      }
    }
  }
}