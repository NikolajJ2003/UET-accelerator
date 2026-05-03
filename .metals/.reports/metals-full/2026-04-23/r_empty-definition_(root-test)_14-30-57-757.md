error id: file:///C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/test/scala/SystemTopFULLPACKETTester.scala:
file:///C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/test/scala/SystemTopFULLPACKETTester.scala
empty definition using pc, found symbol in pc: 
empty definition using semanticdb
empty definition using fallback
non-local guesses:
	 -chisel3/bo.
	 -chisel3/bo#
	 -chisel3/bo().
	 -chiseltest/bo.
	 -chiseltest/bo#
	 -chiseltest/bo().
	 -scala/util/control/Breaks.bo.
	 -scala/util/control/Breaks.bo#
	 -scala/util/control/Breaks.bo().
	 -bo.
	 -bo#
	 -bo().
	 -scala/Predef.bo.
	 -scala/Predef.bo#
	 -scala/Predef.bo().
offset: 4639
uri: file:///C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/test/scala/SystemTopFULLPACKETTester.scala
text:
```scala
import chisel3._
import chiseltest._
import scala.util.control.Breaks._
import org.scalatest.flatspec.AnyFlatSpec

class SystemTopFULLPACKETTester extends AnyFlatSpec with ChiselScalatestTester {

  "SystemTopTester" should "pass" in {
    test(new SystemTop())
      .withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

        dut.clock.setTimeout(0)

        val testPackets = Seq(
          // (nistE5D, nistE5DAnswers),
          // (nistE4, nistE4Answers),
          // (nistE5, nistE5Answers),
          // (IPv4D, IPv4DAnswers),
          // (IPv4, IPv4Answers),
          // (IPv6D, IPv6DAnswers), 
          // (IPv6, IPv6Answers), 
          (TP1, TP1Answers), 
          (TP2, TP2Answers), 
          (TP3, TP3Answers), 
          (TP4, TP4Answers), 
          (TP5, TP5Answers), 
          // (TP6, TP6Answers), 
          // (TP7, TP7Answers), 
          // (TP8, TP8Answers), 
          // (TP9, TP9Answers), 
          // (TP10, TP10Answers)
        )

        // ── Phase 1: load all packets into memory ──────────────────────────
        var memOffset = 0
        dut.io.testerDataMemWriteEnable.poke(true.B)
        dut.io.testerDataMemEnable.poke(true.B)

        for ((pack, answerPack) <- testPackets) {
          val packet = pack.packet
          val answer = answerPack.packet

          System.out.println(f"\nLoading packet (offset=$memOffset, length=${packet.length})")

          for (i <- 0 until packet.length) {
            dut.io.testerDataMemDataWrite.poke(packet(i))
            dut.io.testerDataMemAddress.poke(memOffset + i)
            dut.clock.step(1)
          }

          // Advance offset: packet data + auth tag space for encrypt
          memOffset += packet.length
          if (!pack.decrypt.litToBoolean) {
            memOffset += 16
          }
        }

        dut.io.testerDataMemEnable.poke(false.B)
        dut.io.testerDataMemWriteEnable.poke(false.B)
        System.out.println("Done loading!")

        // ── Phase 2: run accelerator on each packet ────────────────────────
        memOffset = 0
        System.out.println("\nRunning accelerator...")

        breakable {
          for ((pack, answerPack) <- testPackets) {
            val packet = pack.packet

            dut.io.sKey.poke(pack.SDK)
            dut.io.ivMask.poke(pack.IVMask)
            dut.io.decrypt.poke(pack.decrypt)
            dut.io.aoff.poke(pack.Aoff)
            dut.io.coff.poke(pack.Coff)
            dut.io.encapType.poke(pack.encap_type)

            dut.io.start.poke(true.B)
            val maxInstructions = 20000
            var instructionsCounter = maxInstructions
            var running = true
            while (running) {
              dut.clock.step(1)
              instructionsCounter -= 1
              val done = dut.io.done.peekBoolean()
              running = !done && instructionsCounter > 0
            }

            val cyclesUsed = maxInstructions - instructionsCounter
            System.out.println(f"\ncycles: $cyclesUsed")

            if (instructionsCounter == 0) {
              System.out.println("TIMEOUT — breaking")
              break()
            }

            val auth = dut.io.authenticated.peekBoolean()
            if (pack.decrypt.litToBoolean) {
              System.out.println(f"Authenticated: $auth")
            }

            dut.io.start.poke(false.B)
            dut.clock.step(1)

            System.out.println(f"Time: ${cyclesUsed / (packet.length - 1)} cycles/byte")

            // Advance offset to match load phase
            memOffset += packet.length
          }
        }

        // ── Phase 3: read back and verify results ──────────────────────────
        dut.io.testerDataMemEnable.poke(true.B)
        dut.io.testerDataMemWriteEnable.poke(false.B)
        System.out.println("\nReading back results...")

        memOffset = 0

        for ((pack, answerPack) <- testPackets) {
          val packet  = pack.packet
          val answer  = answerPack.packet
          val resultOffset = 32768 + memOffset

          System.out.println(f"\nPacket results (resultOffset=$memOffset, expected=${answer.length} bytes)")
          val boTot = true
          for (count <- 0 until answer.length) {
            // Poke address, step so memory latches it, then read
            dut.io.testerDataMemAddress.poke(resultOffset + count)
            dut.clock.step(1)
            val result = f"${dut.io.testerDataMemDataRead.peekInt()}%02X"
            val bo = result.equals(answer(count))
            boTot = bo@@ && 
            if (bo) {
              if (pack.decrypt.litToBoolean) {
                System.out.print(f"Plaintext $count: $result  expected: ${answer(count)}  match: ${bo}")
              } else if (count >= answer.length - 16) {
                System.out.print(f"AuthTag   $count: $result  expected: ${answer(count)}  match: ${bo}")
              } else {
                System.out.print(f"Ciphertext $count: $result  expected: ${answer(count)}  match: ${bo}")
              }
            } else {
              if (pack.decrypt.litToBoolean) {
                System.out.println(f"Plaintext $count: $result  expected: ${answer(count)}  match: ${bo}")
              } else if (count >= answer.length - 16) {
                System.out.println(f"AuthTag   $count: $result  expected: ${answer(count)}  match: ${bo}")
              } else {
                System.out.println(f"Ciphertext $count: $result  expected: ${answer(count)}  match: ${bo}")
              }
            }
            
          }

          // Advance offset to match load phase
          memOffset += answer.length
          if (pack.decrypt.litToBoolean) {
            memOffset += 16
          }
        }
        // for (count <- 0 until memOffset) {
        //   // Poke address, step so memory latches it, then read
        //   dut.io.testerDataMemAddress.poke(count)
        //   dut.clock.step(1)
        //   val result = f"${dut.io.testerDataMemDataRead.peekInt()}%02X"

        //   System.out.println(f"addr $count: $result")
        // }

        dut.io.testerDataMemEnable.poke(false.B)
        System.out.println("\nEnd of simulation")
      }
  }
}

```


#### Short summary: 

empty definition using pc, found symbol in pc: 