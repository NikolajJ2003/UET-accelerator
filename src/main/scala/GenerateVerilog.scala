//generate verilog for synthesizing
import chisel3._
import circt.stage.ChiselStage

object GenerateVerilog extends App {
  ChiselStage.emitSystemVerilogFile(new SystemTop)
}
