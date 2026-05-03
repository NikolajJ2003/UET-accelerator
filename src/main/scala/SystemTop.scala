//System top connect module IO
import chisel3._
import chisel3.util._
import dataclass.data

class SystemTop extends Module {
  val io = IO(new Bundle {
    val done = Output(Bool())
    val start = Input(Bool())

    //System connections
    val sKey = Input(UInt(256.W))
    val ivMask = Input(UInt(96.W))
    val aoff = Input(UInt(16.W))
    val coff = Input(UInt(16.W))
    val encapType = Input(UInt(2.W))
    val decrypt = Input(Bool())
    val authenticated = Output(Bool())

    //tester connections
    val testerDataMemEnable = Input(Bool())
    val testerDataMemAddress = Input(UInt(16.W))
    val testerDataMemDataRead = Output(UInt(8.W))
    val testerDataMemWriteEnable = Input(Bool())
    val testerDataMemDataWrite = Input(UInt(8.W))
  })

  //Creating components
  val dataMemory = Module(new DataMemory())
  val aes = Module(new AES())
  val sBox = Module(new RijndaelSBox())
  val accelerator = Module(new Accelerator())
  val g = Module(new G())
  val gfm = Module(new GFM())
  val dataReader = Module(new DataReader())
  val roundKeyFinder = Module(new RoundKeyFinder())

  //Connect roundKeyFinder and sbox
  roundKeyFinder.io.lookUpIn := sBox.io.output

  //connect dataReader
  dataReader.io.aoff := io.aoff
  dataReader.io.coff := io.coff
  dataReader.io.ivMask := io.ivMask
  dataReader.io.encapType := io.encapType

  //Connect Accelerator
  io.done := accelerator.io.done
  accelerator.io.start := io.start
  accelerator.io.sKeyIn := io.sKey
  accelerator.io.decrypt := io.decrypt
  io.authenticated := accelerator.io.authenticated
  //io.address := dataReader.io.addressOut

  //Connect g and sbox
  g.io.lookUpIn := sBox.io.output

  //Connect roundKeyFinder and g
  g.io.start := roundKeyFinder.io.funcGStart
  g.io.input := roundKeyFinder.io.funcGOut
  roundKeyFinder.io.funcGIn := g.io.output
  roundKeyFinder.io.funcGDone := g.io.done

  //Connect AES and RoundKeyFinder
  aes.io.roundKey := roundKeyFinder.io.roundKey
  aes.io.ready := roundKeyFinder.io.ready
  roundKeyFinder.io.newRoundKey := aes.io.newRoundKey
  roundKeyFinder.io.reset := aes.io.reset
  roundKeyFinder.io.start := aes.io.startRKF
  roundKeyFinder.io.sKey := aes.io.rKFsKey
  roundKeyFinder.io.state := aes.io.state

  //Connect Accelerator and AES
  aes.io.input := accelerator.io.aesOut
  accelerator.io.aesIn := aes.io.output
  aes.io.start := accelerator.io.aESstart
  accelerator.io.aESdone := aes.io.done
  aes.io.sKey := accelerator.io.sKeyOut
  aes.io.len := accelerator.io.blockLenAES

  //Connect Accelerator and GFM
  gfm.io.x := accelerator.io.gfmOutx
  gfm.io.y := accelerator.io.gfmOuty
  accelerator.io.gfmIn := gfm.io.result
  gfm.io.start := accelerator.io.gfmStart
  accelerator.io.gfmDone := gfm.io.done

  //Connect Accelerator and Datamemory
  dataMemory.io.address := dataReader.io.addressOut
  dataMemory.io.dataWrite :=  dataReader.io.dataWrite
  dataMemory.io.writeEnable := dataReader.io.writeEnable
  
  //Connect DataReader and Datamemory
  dataReader.io.dataRead := dataMemory.io.dataRead

  //Connect Accelerator and DataReader
  dataReader.io.addressIn:= accelerator.io.addressOut
  dataReader.io.start := accelerator.io.dataReaderStart
  accelerator.io.dataReaderDone := dataReader.io.done
  accelerator.io.dataReaderLen := dataReader.io.lenOut
  dataReader.io.lenIn := accelerator.io.blockLenDR
  accelerator.io.dataReaderIn := dataReader.io.output
  dataReader.io.input := accelerator.io.dataReaderOut
  dataReader.io.writeStart := accelerator.io.dataReaderWrite
  accelerator.io.dataWriteDone := dataReader.io.dataWriteDone
  accelerator.io.iv := dataReader.io.iv
  accelerator.io.packetLen := dataReader.io.packetLen
  accelerator.io.encrypt := dataReader.io.encrypt
  accelerator.io.ready := dataReader.io.ready
  accelerator.io.readReady := dataReader.io.readReady
  accelerator.io.addressIn := dataReader.io.addressOut
  dataReader.io.newPacket := accelerator.io.done
  //dataReader.io.writeEnable := dataReader.io.writeEnable

  //Connect SBox to G,AES,RoundKeyFinder
  aes.io.lookUpIn := sBox.io.output
  sBox.io.input := Mux(g.io.gsbox, g.io.lookUpOut, Mux(roundKeyFinder.io.enableLookUpTable, roundKeyFinder.io.lookUpOut, aes.io.lookUpOut))

  //This signals are used by the tester for loading and dumping the data memory content
  dataMemory.io.testerAddress := io.testerDataMemAddress
  io.testerDataMemDataRead := dataMemory.io.testerDataRead
  dataMemory.io.testerDataWrite := io.testerDataMemDataWrite
  dataMemory.io.testerEnable := io.testerDataMemEnable
  dataMemory.io.testerWriteEnable := io.testerDataMemWriteEnable
}