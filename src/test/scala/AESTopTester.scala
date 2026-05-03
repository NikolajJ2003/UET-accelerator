//AES tester only
import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import scala.util.control.Breaks._
import java.util


class AESTopTester extends AnyFlatSpec with ChiselScalatestTester {

  "AESTopTester" should "pass" in {
    test(new AESTop())
      .withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

        dut.clock.setTimeout(0)

        //Do not run the CPU
        dut.io.start.poke(false.B)

        var packet = Packets.aes_ecb
        var answer = Answers.aes_ecb
        var result = ""
        dut.io.sKey.poke(packet(0))
        

        System.out.println("\nRun the simulation")
        breakable {
        for (address <- 1 to packet.length - 1) {
            dut.io.DataWrite.poke(packet(address))
            dut.io.start.poke(true.B)
            dut.io.len.poke(16.U)
            var running = true
            var maxInstructions = 600
            var instructionsCounter = maxInstructions
            var done = false
            while (running) {
                dut.clock.step(1)
                instructionsCounter = instructionsCounter - 1
                done = dut.io.done.peekBoolean()
                running = done == false && instructionsCounter > 0
            }
            result = f"${dut.io.DataRead.peekInt()}%032X"
            System.out.println(f"\r\nCiphertext${address-1}: ${result} ${result.equals(answer(address-1))} Time: ${maxInstructions - instructionsCounter} cycles")
            dut.clock.step(1)

            dut.io.start.poke(false.B)
            dut.clock.step(5)
            if (instructionsCounter == 0) {
              break()
            }
        }}

        System.out.println("\r\n")
        System.out.println("End of simulation")
      }
  }
}

