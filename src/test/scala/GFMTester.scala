//128 bit Galoi's field multiplier tester
import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class GFMTester extends AnyFlatSpec with ChiselScalatestTester {

  "GFM" should "pass with known test vectors" in {
    test(new GFM())
      .withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

        dut.clock.setTimeout(0)
        //test vectors s,y,Expected result
        var testVects = Array(BigInt("00000000000000000000000000000000",16),BigInt("66e94bd4ef8a2c3b884cfa59ca342b2e",16),BigInt("00000000000000000000000000000000",16), //Test Vector 1 (Zero)
                              BigInt("80000000000000000000000000000000",16),BigInt("66E94BD4EF8A2C3B884CFA59CA342B2E",16),BigInt("66E94BD4EF8A2C3B884CFA59CA342B2E",16), //Test Vector 2 (One)
                              BigInt("66E94BD4EF8A2C3B884CFA59CA342B2E",16),BigInt("66E94BD4EF8A2C3B884CFA59CA342B2E",16),BigInt("A569901BB4B18906F5059D24465C904D",16), //Test Vector 3 (Self multiply)
                              BigInt("0388DACE60B6A392F328C2B971B2FE78",16),BigInt("66E94BD4EF8A2C3B884CFA59CA342B2E",16),BigInt("5E2EC746917062882C85B0685353DEB7",16), //Test Vector 4 (NIST GCM Example)
                              BigInt("5E2EC746917062882C85B0685353DEB7",16),BigInt("A569901BB4B18906F5059D24465C904D",16),BigInt("E3BC2CD6AF58534CD3DFF12BFCE21E68",16), //Test Vector 5 (Another Known Pair)
                              BigInt("cea7403d4d606b6e074ec5d3baf39d18",16),BigInt("dc95c078a2408989ad48a21492842087",16),BigInt("FD6AB7586E556DBA06D69CFE6223B262",16), // from nist testcase 14
                              BigInt("acbef20579b4b8ebce889bac8732dad7",16),BigInt("ed95f8e164bf3213febc740f0bd9c4af",16),BigInt("4DB870D37CB75FCB46097C36230D1612",16) //BouncyCastle test vec
                              )

        var count = 0
        while(count < testVects.length) {
          dut.io.start.poke(false.B)
          dut.clock.step(1)
          
          dut.io.x.poke(testVects(count))
          count += 1
          dut.io.y.poke(testVects(count))
          count += 1
          dut.io.start.poke(true.B)
          dut.clock.step(1)
          
          var running = true
          var cycles = 0
          while (running && cycles < 200) {
            cycles += 1
            dut.clock.step(1)
            running = !dut.io.done.peekBoolean()
          }
          var result = {dut.io.result.peekInt()} 
          System.out.println(f"Output:   ${result}%032X ${result == testVects(count)}")
          System.out.println(s"Cycles:   $cycles")
          
          dut.io.start.poke(false.B)
          dut.clock.step(5)
          count += 1
        }
        
        System.out.println("\n=== Tests completed ===")
      }
  }
}
