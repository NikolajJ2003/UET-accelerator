error id: file:///C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/main/scala/AES.scala:W
file:///C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/main/scala/AES.scala
empty definition using pc, found symbol in pc: 
semanticdb not found

found definition using fallback; symbol W
offset: 1128
uri: file:///C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/main/scala/AES.scala
text:
```scala
import chisel3._
import chisel3.util._

class AES extends Module {
  val io = IO(new Bundle {
    val start = Input(Bool ())
    val done = Output(Bool ())

    //connections to Accelerator
    val input = Input(UInt(128.W))
    val output = Output(UInt(128.W))
    
    //metadata
    val sKey = Input(UInt(256.W))
    val len = Input(UInt(5.W))

    //connections to Substitution box (S box)
    val lookUpOut = Output(Vec(16, UInt(8.W)))
    val lookUpIn = Input(Vec(16, UInt(8.W)))
    
    //connections to Round Key finder (RKF)
    val roundKey = Input(Vec(8, UInt(32.W)))
    val ready = Input(Bool())
    val newRoundKey = Output(Bool())
    val startRKF = Output(Bool())
    val rKFsKey = Output(UInt(256.W))
    val reset = Output(Bool())
    val state = Output(UInt(3.W)) //outpute state to prevent S box overlap
  })

  def mul2(a: UInt): UInt = { //8 bit GFM
    val shifted = (a << 1)(7, 0)    
    shifted ^ ("h1B".U(8.W) & Fill(8, a(7)))
  }

  def mul3(a: UInt): UInt = { //8 bit GFM
    mul2(a) ^ a
  }

  // ---------- Registers ----------
  val block = Reg(UInt(128.W@@))
  val outbytes = RegInit(VecInit(Seq.fill(16)(0.U(8.W))))
  val roundCount = RegInit(0.U(4.W))
  val roundKey = RegInit(VecInit(Seq.fill(4)(0.U(32.W))))
  val sKey = RegInit(VecInit(Seq.fill(8)(0.U(32.W))))
  val roundCountODD = Reg(Bool ())
  val startRKF = Reg(Bool ())
  val wordCount = RegInit(7.U(3.W))

  val state = RegInit(0.U(3.W))
  val idle :: findRoundKey :: xOR :: subBytes :: shiftAndMix :: partiel :: done :: Nil = Enum(7)
  // ---------- Default val ----------
  startRKF := false.B

  // ---------- Default I/O ----------
  io.lookUpOut := 0.U.asTypeOf(Vec(16, UInt(8.W)))
  io.done := false.B
  io.output := 0.U
  io.newRoundKey := false.B
  io.reset := false.B
  io.startRKF := startRKF
  io.rKFsKey := sKey.asUInt
  io.state := state

  // ---------- FSMD ----------
  switch(state) {

    //state: 0
    is(idle) {
      when(io.start) {
        roundCount := 0.U
        roundCountODD := false.B
        block := io.input
        roundKey := io.sKey(255,128).asTypeOf(Vec(4, UInt(32.W)))
        sKey := io.sKey.asTypeOf(Vec(8, UInt(32.W)))
        startRKF := true.B
        state := xOR //next state
      }
    }

    //state: 1
    is(findRoundKey) {
      when(roundCount === 14.U) { //final row shift with no collum shift
        block := Cat(outbytes(15),outbytes(10),outbytes(5),outbytes(0),outbytes(11),outbytes(6),outbytes(1),outbytes(12),outbytes(7),outbytes(2),outbytes(13),outbytes(8),outbytes(3),outbytes(14),outbytes(9),outbytes(4)) //Final shift
      }
      when(io.ready) { //wait for packet metadata
        when(roundCountODD) { //only need new key every other round
          roundKey := io.roundKey.slice(0, 4)
          state := xOR //next state
        } .otherwise {
          roundKey := io.roundKey.slice(4, 8)
          io.newRoundKey := true.B
          state := xOR //next state
        }
      }
    }

    //state: 2
    is(xOR) { //apply key
        outbytes := (block ^ roundKey.asUInt).asTypeOf(Vec(16, UInt(8.W)))
        roundCount := roundCount + 1.U
        roundCountODD := roundCountODD ^ true.B
        when(roundCount === 14.U) { //next state
          state := partiel 
        } .otherwise{
          state := subBytes
        }
        
    }

    //state: 3
    is(subBytes) { //Substitute bytes every round
      for (i <- 0 until 16) { //Sub all bytes
        io.lookUpOut(i) := outbytes(i)
      }
      outbytes := io.lookUpIn //save to register
      when(roundCount === 14.U) { //next state
          state := findRoundKey
        } .otherwise{
          state := shiftAndMix 
        }
    }
    
    //state: 4
    is(shiftAndMix) { //Row shift and Collum mix
      // Column 0: outbytes indices 15,10,5,0
      val r0  = mul2(outbytes(15)) ^ mul3(outbytes(10)) ^ outbytes(5)  ^ outbytes(0)
      val r1  = outbytes(15)       ^ mul2(outbytes(10)) ^ mul3(outbytes(5))  ^ outbytes(0)
      val r2  = outbytes(15)       ^ outbytes(10)       ^ mul2(outbytes(5))  ^ mul3(outbytes(0))
      val r3  = mul3(outbytes(15)) ^ outbytes(10)       ^ outbytes(5)  ^ mul2(outbytes(0))

      // Column 1: outbytes indices 11,6,1,12
      val r4  = mul2(outbytes(11)) ^ mul3(outbytes(6))  ^ outbytes(1)  ^ outbytes(12)
      val r5  = outbytes(11)       ^ mul2(outbytes(6))  ^ mul3(outbytes(1))  ^ outbytes(12)
      val r6  = outbytes(11)       ^ outbytes(6)        ^ mul2(outbytes(1))  ^ mul3(outbytes(12))
      val r7  = mul3(outbytes(11)) ^ outbytes(6)        ^ outbytes(1)  ^ mul2(outbytes(12))

      // Column 2: outbytes indices 7,2,13,8
      val r8  = mul2(outbytes(7))  ^ mul3(outbytes(2))  ^ outbytes(13) ^ outbytes(8)
      val r9  = outbytes(7)        ^ mul2(outbytes(2))  ^ mul3(outbytes(13)) ^ outbytes(8)
      val r10 = outbytes(7)        ^ outbytes(2)        ^ mul2(outbytes(13)) ^ mul3(outbytes(8))
      val r11 = mul3(outbytes(7))  ^ outbytes(2)        ^ outbytes(13) ^ mul2(outbytes(8))

      // Column 3: outbytes indices 3,14,9,4
      val r12 = mul2(outbytes(3))  ^ mul3(outbytes(14)) ^ outbytes(9)  ^ outbytes(4)
      val r13 = outbytes(3)        ^ mul2(outbytes(14)) ^ mul3(outbytes(9))  ^ outbytes(4)
      val r14 = outbytes(3)        ^ outbytes(14)       ^ mul2(outbytes(9))  ^ mul3(outbytes(4))
      val r15 = mul3(outbytes(3))  ^ outbytes(14)       ^ outbytes(9)  ^ mul2(outbytes(4))

      block := Cat(r0,r1,r2,r3,r4,r5,r6,r7,r8,r9,r10,r11,r12,r13,r14,r15) //save to register
      state := findRoundKey //next state
    }

    is(partiel) { //incase of partiel block change extra bytes to 0
      outbytes := VecInit(
        (0 until 16).map { i =>
          Mux((i.U) < (16.U - io.len), 0.U(8.W), outbytes(i))
        }
      )
      state := done //next state
    }

    //state: 6
    is(done) { //AES finished
      io.output := outbytes.asUInt
      io.done := true.B
      io.reset := true.B
      when(!io.start) { //hold output till turned off
        state := idle
      }
    }
  }
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: 