//Round key finder module findes the next round key from the secret key
import chisel3._
import chisel3.util._

class RoundKeyFinder extends Module {
  val io = IO(new Bundle {
    //connections to AES module
    val start = Input(Bool())
    val reset = Input(Bool())
    val newRoundKey = Input(Bool())
    val ready = Output(Bool())
    val sKey = Input(UInt(256.W))
    val roundKey = Output(Vec(8, UInt(32.W)))
    val state = Input(UInt(3.W))

    //connections to G module
    val funcGIn = Input(UInt(32.W))
    val funcGDone = Input(Bool())
    val funcGOut = Output(UInt(40.W))
    val funcGStart = Output(Bool())

    //connection to supstitution box (S box)
    val lookUpOut = Output(Vec(16, UInt(8.W)))
    val lookUpIn = Input(Vec(16, UInt(8.W)))

    //activate s box connections 
    val enableLookUpTable = Output(Bool())

  })

  // ---------- Registers ----------
  val wordCount = RegInit(0.U(3.W))
  val funcGStart = RegInit(false.B)
  val roundCont = RegInit(1.U(8.W))
  val sKey = RegInit(VecInit(Seq.fill(8)(0.U(32.W))))
  val ready = RegInit(false.B)

  // ---------- Default I/O ----------
  io.lookUpOut := 0.U.asTypeOf(Vec(16, UInt(8.W)))
  io.funcGStart := funcGStart
  io.funcGOut := 0.U
  io.ready := ready
  io.roundKey := sKey
  io.enableLookUpTable := false.B

  val state = RegInit(0.U(2.W))
  val idle :: calculating :: done :: Nil = Enum(3)

when(io.reset) { //reset values when new packet begins
    state := idle
    io.funcGStart := false.B
    funcGStart := false.B
}

switch(state) {
    is(idle) { //off state
        funcGStart := false.B
        io.funcGStart := false.B
        when(io.start) { //set starting values
            state := calculating
            wordCount := 7.U
            roundCont := 1.U
            sKey := io.sKey.asTypeOf(Vec(8, UInt(32.W)))
            ready := false.B
        }
    }
    is(calculating) { //calculate the next round key
        when(roundCont(0).asBool) { //beign g fucntion
            funcGStart := true.B
            io.funcGStart := true.B      
            io.funcGOut:= Cat(sKey(0),roundCont)
            roundCont := (roundCont << 1)
        }
        when(wordCount === 7.U) { // xor with G function input
            when(io.funcGDone) {
                sKey(wordCount) := sKey(wordCount) ^ io.funcGIn
                wordCount := wordCount - 1.U
                funcGStart := false.B
                state := calculating //repeat
            }   
        } .elsewhen(wordCount === 0.U) { //last word
            sKey(wordCount) := sKey(wordCount) ^ sKey(wordCount + 1.U)
            wordCount := 7.U
            state := done //next state
        } .elsewhen(wordCount === 3.U) { //supstitute word
            io.ready := true.B
            ready := true.B
            when(io.state =/= 3.U) { //prevent S box overlap
                io.enableLookUpTable := true.B
                for (i <- 0 until 4) {
                io.lookUpOut(i) := sKey(4).asTypeOf(Vec(4, UInt(8.W)))(i)
                }
                for (i <- 4 until 16) {
                io.lookUpOut(i) := 0.U
                }
                sKey(wordCount) := sKey(wordCount) ^ Cat(
                io.lookUpIn(3), io.lookUpIn(2), io.lookUpIn(1), io.lookUpIn(0)
                )
                wordCount := wordCount - 1.U
                state := calculating
            }
        }.otherwise{ //xor
            sKey(wordCount) := sKey(wordCount) ^ sKey(wordCount + 1.U)
            wordCount := wordCount - 1.U
            state := calculating
        }
    }
    is(done) { // module finsished
        ready := true.B
        io.ready := true.B
        io.roundKey := sKey
        when(io.state =/= 2.U) { //start G function for next key while preventing S box overlap
            funcGStart := true.B
            io.funcGStart := true.B      
            io.funcGOut:= Cat(sKey(0),roundCont)
            roundCont := (roundCont << 1)
            when(io.newRoundKey) { //find next key
                state := calculating
                ready := false.B
        }
        }
        
    }
}

}