//System top tester (outdated)
// import chisel3._
// import chiseltest._
// import org.scalatest.flatspec.AnyFlatSpec
// import java.util



// class SystemTopTester extends AnyFlatSpec with ChiselScalatestTester {

//   "SystemTopTester" should "pass" in {
//     test(new SystemTop())
//       .withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

//         dut.clock.setTimeout(0)

//         //Do not run the CPU
//         dut.io.start.poke(false.B)

//         //Load the data memory with pakket data
//         System.out.print("\nLoading the data memory with pakket data... ")
//         var packet = Packets.nistGCM16D
//         var answer = Answers.nistGCM16D
//         //var encrypt = Encryption.nistE4
//         for (address <- 0 to packet.length - 4) {
//           dut.io.testerDataMemEnable.poke(true.B)
//           dut.io.testerDataMemWriteEnable.poke(true.B)
//           dut.io.testerDataMemAddress.poke(address)
//           dut.io.testerDataMemDataWrite.poke(packet(address+3))
//           dut.clock.step(1)
//         }
//         dut.io.testerDataMemEnable.poke(false.B)
//         System.out.println("Done!")

//         //Run the simulation of the accelerator
//         System.out.println("\nRun the simulation of the accelerator")
//         //Start the accelerator
//         dut.io.sKey.poke(packet(0))
//         dut.io.iv.poke(packet(1))
//         dut.io.decrypt.poke(packet(2).B)
//         if (packet(2) == 1) {dut.io.len.poke(answer.length-1)} 
//         else {dut.io.len.poke(answer.length-17)}
//         dut.io.start.poke(true.B)
//         var running = true
//         var maxInstructions = 5000
//         var instructionsCounter = maxInstructions
//         var done = false
//         while (running) {
//           //System.out.print("\rRunning cycle: " + (maxInstructions - instructionsCounter))
//           dut.clock.step(1)
//           instructionsCounter = instructionsCounter - 1
//           done = dut.io.done.peekBoolean()
//           running = done == false && instructionsCounter > 0
//         }
//         System.out.print("\rcycles: " + (maxInstructions - instructionsCounter))
        
//         var auth = dut.io.decrypt.peekBoolean()
//         dut.io.start.poke(false.B)
//         dut.clock.step(1)
//         System.out.println("\r\n")

//         var result = ""
//         //var count = 0
//         // for (address <- 0 to packet.length - 1) {
//         //   dut.io.testerDataMemEnable.poke(true.B)
//         //   dut.io.testerDataMemWriteEnable.poke(false.B)
//         //   dut.io.testerDataMemAddress.poke(address)
//         //   result = f"${dut.io.testerDataMemDataRead.peekInt()}%032x"
//         //   System.out.println(f"plaintext${address}:  ${result}")
//         //   dut.clock.step(1)
//         // }
          
//         var address = 32768
//         result = ""
//         for (count <- 0 to answer.length - 1) {
//           dut.io.testerDataMemEnable.poke(true.B)
//           dut.io.testerDataMemWriteEnable.poke(false.B)
//           dut.io.testerDataMemAddress.poke(address + count)
//           result = f"${dut.io.testerDataMemDataRead.peekInt()}%02X"
//           if (packet(2) == 1) {
//             System.out.println(f"Plaintext${count}: ${result} ${result.equals(answer(count))}")
//           } else if (count > answer.length-17) {
//             System.out.println(f"AuthTag: ${result} ${result.equals(answer(count))}")
//           } else {
//             System.out.println(f"Ciphertext${count}: ${result} ${result.equals(answer(count))}")
//           }
//           //System.out.println(f"${result}")
//           dut.clock.step(1)
//         }
//         if (packet(2) == 1) {
//           System.out.println(f"packet authenticated: ${auth}")
//         }
//         System.out.println(f"Time: ${(maxInstructions - instructionsCounter)/(packet.length-3)} cycles/byte")
//         System.out.println("\r\n")
//         System.out.println("End of simulation")
//       }
//   }
// }

