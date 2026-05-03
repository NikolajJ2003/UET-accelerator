//G modules preforms g function in keyfinding algorithem
import chisel3._
import chisel3.util._

class G extends Module {
  val io = IO(new Bundle {
    //connection to keyfinder module
    val start = Input(Bool())
    val done = Output(Bool())
    val input  = Input(UInt(40.W))
    val output = Output(UInt(32.W))

    //connection to Supstitution box (S box)
    val lookUpIn = Input(Vec(16, UInt(8.W)))
    val lookUpOut = Output(Vec(16, UInt(8.W)))

    //activate connection between S box and G module
    val gsbox = Output(Bool())
  })
  //defualt output
  io.gsbox := false.B
  io.done := false.B
  io.output := 0.U
  io.lookUpOut := 0.U.asTypeOf(Vec(16, UInt(8.W)))

  // ---------- Registers ----------
  val word = RegInit(VecInit(Seq.fill(4)(0.U(8.W))))
  val roundCont = Reg(UInt(32.W))
  val byteCount = RegInit(0.U(2.W))

  val state = RegInit(0.U(3.W))
  val idle :: subBytes :: xOR :: done :: Nil = Enum(4)
  // ---------- FSMD ----------
  switch(state) {
    is(idle){
      when(io.start) { //save input
        word(0) := io.input(31,24)
        word(1) := io.input(23,16)
        word(2) := io.input(15,8)
        word(3) := io.input(39,32)
        roundCont := Cat(0.U(24.W),io.input(7,0))
        state := subBytes //next state
      }
    }

    is(subBytes) { //supstitute bytes
      io.gsbox := true.B
      for (i <- 0 until 4) {
        io.lookUpOut(i) := word(i)
      }
      for (i <- 4 until 16) {
        io.lookUpOut(i) := 0.U
      }
      for (i <- 0 until 4) {
        word(i) := io.lookUpIn(i)
      }
      state := xOR 
    }

    is(xOR) { //xor bytes with round constant
        word := (word.asUInt ^ roundCont).asTypeOf(Vec(4, UInt(8.W))).reverse
        state := done //next state
    }

    is (done) { //module finished
        io.output := word.asUInt
        io.done := true.B
        when(!io.start) { //hold output
            state := idle
        }
    }

  }
}