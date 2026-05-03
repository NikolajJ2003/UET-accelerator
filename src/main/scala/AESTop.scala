//AES TOP for testing AES only not used in full accelerator
import chisel3._
import chisel3.util._
import dataclass.data

class AESTop extends Module {
  val io = IO(new Bundle {
    val done = Output(Bool())
    val start = Input(Bool())

    val sKey = Input(UInt(256.W))
    val len = Input(UInt(5.W))
    val DataRead = Output(UInt(128.W))
    val DataWrite = Input(UInt(128.W))


  })

  //Creating components
  //val dataMemory = Module(new DataMemory())
  val aes = Module(new AES())
  val sBox = Module(new RijndaelSBox())
  //val accelerator = Module(new Accelerator)
  val g = Module(new G())
  val roundKeyFinder = Module(new RoundKeyFinder())
  //val gfm = Module(new GFM)

  //Connect roundKeyFinder and sbox
  roundKeyFinder.io.lookUpIn := sBox.io.output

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

  //Connect AES
  io.done := aes.io.done
  aes.io.start := io.start
  aes.io.sKey := io.sKey
  aes.io.input := io.DataWrite
  io.DataRead := aes.io.output
  aes.io.len := io.len

  //Connect SBox and aes
  aes.io.lookUpIn := sBox.io.output
  sBox.io.input := Mux(g.io.gsbox, g.io.lookUpOut, Mux(roundKeyFinder.io.enableLookUpTable, roundKeyFinder.io.lookUpOut, aes.io.lookUpOut))
}