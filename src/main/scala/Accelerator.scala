import chisel3._
import chisel3.util._

class Accelerator extends Module {
  val io = IO(new Bundle {// define connections
    val start = Input(Bool())
    val done = Output(Bool())

    //connections to AES
    val aESstart = Output(Bool())
    val aESdone = Input(Bool())
    val aesOut = Output(UInt(128.W))
    val aesIn = Input(UInt(128.W))

    //packet metadate
    val sKeyOut = Output(UInt(256.W))
    val sKeyIn = Input(UInt(256.W))
    val iv = Input(UInt(96.W))
    val packetLen = Input(UInt(16.W))
    val blockLenDR = Output(UInt(5.W))
    val blockLenAES = Output(UInt(5.W))

    //connections to DataReader
    val addressOut = Output(UInt(16.W))
    val dataReaderIn = Input(UInt(128.W))
    val dataReaderOut = Output(UInt(128.W))
    val dataReaderDone = Input(Bool())
    val dataWriteDone = Input(Bool())
    val dataReaderStart = Output(Bool())
    val dataReaderLen = Input(UInt(5.W))
    val addressIn = Input(UInt(16.W))
    val dataReaderWrite = Output(Bool())

    //connections to galois feild multiplier (GFM)
    val gfmStart = Output(Bool())
    val gfmDone = Input(Bool()) 
    val gfmOutx = Output(UInt(128.W))
    val gfmOuty = Output(UInt(128.W))
    val gfmIn = Input(UInt(128.W))

    //encryption signals
    val encrypt = Input(Bool())
    val decrypt = Input(Bool())
    val authenticated = Output(Bool())
    val ready = Input(Bool()) //metadata values ready
    val readReady = Input(Bool())
  })
  //define registers
  val state = RegInit(0.U(3.W))
  val idle :: findH :: sWait :: write :: addLen :: done :: Nil = Enum(6)
  val h = RegInit(0.U(128.W))
  val j0 = RegInit(0.U(128.W))
  val iv = RegInit(0.U(96.W))
  val cb = RegInit(2.U(32.W))
  val block = RegInit(0.U(128.W))
  val authTag = RegInit(0.U(128.W))
  val aData = RegInit(0.U(64.W))
  val cData = RegInit(0.U(64.W))
  val blockLen = RegInit(0.U(5.W))
  val address = RegInit(0.U(16.W))
  val byteCount = RegInit(15.U(4.W))
  val gfmStart = RegInit(0.U(1.W))
  val timeToAddLen = RegInit(0.U(1.W))


  // ---------- Default I/O ----------
  io.addressOut := 0.U
  io.sKeyOut := 0.U
  io.aESstart := false.B
  io.done := false.B
  io.gfmStart := gfmStart
  io.aesOut := 0.U
  io.gfmOutx := 0.U
  io.gfmOuty := 0.U
  io.dataReaderStart := true.B
  io.dataReaderOut := 0.U
  io.dataReaderWrite := false.B
  io.blockLenDR := 0.U
  io.blockLenAES := blockLen
  io.authenticated := false.B

  // ---------- FSMD ----------
  switch(state) {
    is(idle) { // idle state (off)
      io.dataReaderStart := false.B
      when(io.start) {
        //set starting values
        h := 0.U
        j0 := 0.U
        iv := 0.U
        cb := 2.U
        block := 0.U
        authTag := 0.U
        aData := 0.U
        cData := 0.U
        blockLen := 0.U
        byteCount := 15.U
        gfmStart := 0.U
        timeToAddLen := 0.U
        io.dataReaderStart := true.B
        state := findH //next state
      }
    }

    is(findH) {
      //begin H value encryption
      io.sKeyOut := io.sKeyIn
      blockLen := 16.U
      io.aESstart := true.B
      io.aesOut := h

      when(io.aESdone) { //wait for encryption
        io.aESstart := false.B
        h := io.aesIn

        when(!io.encrypt && io.readReady) { //if AAD
          //begin multiplier
          io.gfmOutx := io.aesIn
          io.gfmOuty := io.dataReaderIn
          gfmStart := true.B
          io.gfmStart := true.B

          //read from data reader
          io.dataReaderWrite := true.B
          blockLen := io.dataReaderLen
          io.blockLenDR := io.dataReaderLen -1.U
          io.dataReaderOut := io.dataReaderIn
          address := io.addressIn
          aData := aData + (io.dataReaderLen << 3)
          state := sWait //next state
        } .elsewhen(io.encrypt) {state := sWait} //if no AAD
      }
    }

    is(sWait) { //wait for encryption
      when(io.encrypt && io.ready && io.readReady) { //if encryption on
        //begin encryption
        io.sKeyOut := io.sKeyIn
        io.aESstart := true.B //start AES module
        blockLen := io.dataReaderLen //read block length default 16
        io.aesOut := Cat(io.iv,cb) //encrypt counter
        when(io.aESdone && io.readReady) { //wait for encryption done
          block := io.dataReaderIn ^ io.aesIn //save cipertext
          address := io.addressIn //save new byte count
          cb := cb +1.U //encriment counter
          io.aESstart := false.B //turn of AES module
          state := write //next state
        }
        when(io.gfmDone) { //wait for GFM finished
          authTag := io.gfmIn
          gfmStart := false.B
          io.gfmStart := false.B
        }
      } .elsewhen(!io.encrypt && io.gfmDone && io.readReady) { //if encryption off
        block := io.dataReaderIn //save plaintext
        address := io.addressIn
        authTag := io.gfmIn
        io.gfmStart := false.B
        gfmStart := false.B
        state := write //next state
      }
    }

    is(write){ //write state
      //start dataReader module for writing
      io.dataReaderWrite := true.B
      io.blockLenDR := io.dataReaderLen -1.U //byte length encase of partiel
      io.dataReaderOut := block //output block

      io.gfmOutx := h //multiply by H

      when (io.decrypt && io.readReady) { //choose data to be authenticated when decrypting package
        io.gfmOuty := io.dataReaderIn ^ authTag //cipertext
      } .elsewhen(!io.decrypt) {
        io.gfmOuty := block ^ authTag //plaintesxt
      }
      //start GFM module
      gfmStart := true.B //register for continued output
      io.gfmStart := true.B //change output no delay
      when(io.encrypt) { //data count
        cData := cData + (io.dataReaderLen << 3)
      } .otherwise {
        aData := aData + (io.dataReaderLen << 3)
      }
      when(address >= io.packetLen) { //check if finished
        state := addLen //next state if finished
      } .otherwise {
        state := sWait //next state if not finished
      }
    }

    is(addLen) { //add data length counter to authTag
      when(j0 === 0.U) { //begin J0 encryption
        io.sKeyOut := io.sKeyIn
        blockLen := 16.U
        io.aESstart := true.B
        io.aesOut := Cat(io.iv,1.U(32.W))
      }
      when(io.gfmDone && !timeToAddLen.asBool) { //when last data authenticated
        authTag := io.gfmIn
        io.gfmStart := false.B
        gfmStart := false.B
        timeToAddLen := 1.U
        state := addLen
      } .elsewhen(timeToAddLen.asBool) { //add multiply data length by H 
        io.gfmOutx := h
        io.gfmOuty := Cat(aData,cData) ^ authTag
        gfmStart := true.B
        io.gfmStart := true.B
      } 
      
      when(timeToAddLen.asBool && io.gfmDone && io.aESdone) { //when datalength authenticated
        io.gfmStart := false.B
        gfmStart := false.B
        authTag := io.gfmIn ^ io.aesIn
        j0 := io.aesIn
        state := done //next state
      }
    }

    is(done) { // module finsihed
      when(io.decrypt && io.readReady) { //when decrypting
        when((authTag ^ io.dataReaderIn) === 0.U) { //compare authentication
          io.authenticated := true.B
        }
        when(!io.start) { //hold outputs till turned off
          state := idle //next state
        }
        io.done := true.B
        io.addressOut := address + 16.U //next package offset space for authtag
      } .elsewhen(!io.decrypt) { //when encrypting
        when(io.dataWriteDone) { //when autTag writen down
          io.dataReaderWrite := false.B
          io.addressOut := address + 16.U //next count for next package
          io.done := true.B
          when(!io.start) { //hold outputs till turned off
            state := idle //next state
          }
        } .otherwise { //write authtag
          io.addressOut := 15.U + address
          io.dataReaderOut := authTag
          io.dataReaderWrite := true.B
          io.blockLenDR := 15.U
        }
      }
    }
  }
}