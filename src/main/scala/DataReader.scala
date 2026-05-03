//dataReader module a medium between data and accelarator to make sure data is read and writen in correct size blocks
import chisel3._
import chisel3.util._

class DataReader extends Module {
  val io = IO(new Bundle {
    val start = Input(Bool()) //turn on
    val done = Output(Bool()) //turn off
    val newPacket = Input(Bool()) //reset

    //connections to accelerator
    val lenOut = Output(UInt(5.W))
    val lenIn = Input(UInt(5.W))
    val output = Output(UInt(128.W))
    val input = Input(UInt(128.W))
    val encrypt = Output(Bool())
    val dataWriteDone = Output(Bool())
    val iv = Output(UInt(96.W))
    val packetLen = Output(UInt(16.W))
    val ready = Output(Bool())
    val readReady = Output(Bool())
    val addressIn = Input(UInt(16.W))

    //system information connections
    val aoff = Input(UInt(16.W))
    val coff = Input(UInt(16.W))
    val ivMask = Input(UInt(96.W))
    val encapType = Input(UInt(2.W))
    
    //connections to datamemory 
    val addressOut = Output(UInt(16.W))
    val dataRead = Input(UInt(8.W))
    val writeStart = Input(Bool())
    val writeEnable = Output(Bool())
    val dataWrite = Output(UInt(8.W))
  })
  // ---------- Registers ----------
  val byteCount = RegInit(15.U(4.W))
  val address = RegInit(0.U(16.W))
  val block = RegInit(VecInit(Seq.fill(16)(0.U(8.W))))
  val len = RegInit(0.U(5.W))
  val dataWriteDone = RegInit(0.U(1.W))
  val encrypt = RegInit(false.B)
  val packetLen = RegInit(0.U(16.W))
  val iv = RegInit(0.U(96.W))
  val sp = RegInit(0.U(1.W))
  val readReady = RegInit(0.U (1.W))
  val nonADDone = RegInit(0.U (1.W))
  val readNonAD = RegInit(0.U (1.W))
  val ready = RegInit(0.U (1.W))
  val datastate = RegInit(0.U (5.W))
  val offset = (RegInit(0.U(16.W)))
  
  val state = RegInit(0.U(3.W))
  val idle :: writeNonAD :: read :: write :: fill :: done :: Nil = Enum(6)

  // ---------- Default I/O ----------
  io.addressOut := address
  io.done := false.B
  io.lenOut := len
  io.output := 0.U
  io.writeEnable := false.B
  io.dataWrite := 0.U
  io.dataWriteDone := dataWriteDone.asBool
  io.encrypt := encrypt
  io.packetLen := packetLen + offset
  io.iv := iv ^ io.ivMask
  io.ready := ready
  io.readReady := readReady.asBool

  //reading package data
  when(!io.writeEnable) { //encap type deside field values
    when(io.encapType === 0.U) {
        when(address === offset + 2.U && datastate === 0.U) {
            packetLen := io.dataRead
            datastate := 1.U
        }
        when(address === offset + 3.U && datastate === 1.U) {
            packetLen := Cat(packetLen(7,0), io.dataRead ) //check correct Len
            datastate := 2.U
        }
        when(address === offset + 12.U && datastate === 2.U) {
            iv := io.dataRead
            datastate := 3.U
        }
        when(address === offset + 13.U && datastate === 3.U) {
            iv := Cat(iv(7,0), io.dataRead)
            datastate := 4.U
        }
        when(address === offset + 14.U && datastate === 4.U) {
            iv := Cat(iv(15,0), io.dataRead)
            datastate := 5.U
        }
        when(address === offset + 15.U && datastate === 5.U) {
            iv := Cat(iv(23,0), io.dataRead)
            datastate := 6.U
        }
        when(address === offset + 24.U && datastate === 6.U) {
            sp := io.dataRead(2)
            datastate := 7.U
        }
        when(sp.asBool) {
            when(address === offset + 28.U && datastate === 7.U) {
                iv := io.dataRead
                datastate := 8.U
            }
            when(address === offset + 29.U && datastate === 8.U) {
                iv := Cat(iv(7,0), io.dataRead)
                datastate := 9.U
            }
            when(address === offset + 30.U && datastate === 9.U) {
                iv := Cat(iv(15,0), io.dataRead)
                datastate := 10.U
            }
            when(address === offset + 31.U && datastate === 10.U) {
                iv := Cat(iv(23,0), io.dataRead)
                datastate := 11.U
            }
            when(address === offset + 32.U && datastate === 11.U) {
                iv := Cat(iv(31,0), io.dataRead)
                datastate := 12.U
            }
            when(address === offset + 33.U && datastate === 12.U) {
                iv := Cat(iv(39,0), io.dataRead)
                datastate := 13.U
            }
            when(address === offset + 34.U && datastate === 13.U) {
                iv := Cat(iv(47,0), io.dataRead)
                datastate := 14.U
            }
            when(address === offset + 35.U && datastate === 14.U) {
                iv := Cat(iv(55,0), io.dataRead)
                datastate := 15.U
            }
            when(address === offset + 36.U && datastate === 15.U) {
                iv := Cat(iv(63,0), io.dataRead)
                datastate := 16.U
            }
            when(address === offset + 37.U && datastate === 16.U) {
                iv := Cat(iv(71,0), io.dataRead)
                datastate := 17.U
            }
            when(address === offset + 38.U && datastate === 17.U) {
                iv := Cat(iv(79,0), io.dataRead)
                datastate := 18.U
            }
            when(address === offset + 39.U && datastate === 18.U) {
                iv := Cat(iv(87,0), io.dataRead)
                datastate := 19.U
            }
            when(address === offset + 40.U) {
                ready := true.B
            }
        } .otherwise {
            when(address === offset + 28.U && datastate === 7.U) {
                iv := Cat(iv(31,0), io.dataRead)
                datastate := 8.U
            }
            when(address === offset + 29.U && datastate === 8.U) {
                iv := Cat(iv(39,0), io.dataRead)
                datastate := 9.U
            }
            when(address === offset + 30.U && datastate === 9.U) {
                iv := Cat(iv(47,0), io.dataRead)
                datastate := 10.U
            }
            when(address === offset + 31.U && datastate === 10.U) {
                iv := Cat(iv(55,0), io.dataRead)
                datastate := 11.U
            }
            when(address === offset + 32.U && datastate === 11.U) {
                iv := Cat(iv(63,0), io.dataRead)
                datastate := 12.U
            }
            when(address === offset + 33.U && datastate === 12.U) {
                iv := Cat(iv(71,0), io.dataRead)
                datastate := 13.U
            }
            when(address === offset + 34.U && datastate === 13.U) {
                iv := Cat(iv(79,0), io.dataRead)
                datastate := 14.U
            }
            when(address === offset + 35.U && datastate === 14.U) {
                iv := Cat(iv(87,0), io.dataRead)
                datastate := 15.U
            }
            when(address === offset + 36.U) {
                ready := true.B
            }
        }

    } .elsewhen(io.encapType === 1.U) {
        when(address === offset + 4.U && datastate === 0.U) {
            packetLen := io.dataRead
            datastate := 1.U
        }
        when(address === offset + 5.U && datastate === 1.U) {
            packetLen := Cat(packetLen(7,0), io.dataRead ) //check correct Len
            datastate := 2.U
        }
        when(address === offset + 44.U && datastate === 2.U) {
            sp := io.dataRead(2)
            datastate := 3.U
        }
        when(sp.asBool) { 
            when(address === offset + 48.U && datastate === 3.U) {
                iv := io.dataRead
                datastate := 4.U
            }
            when(address === offset + 49.U && datastate === 4.U) {
                iv := Cat(iv(7,0),io.dataRead)
                datastate := 5.U
            }
            when(address === offset + 50.U && datastate === 5.U) {
                iv := Cat(iv(15,0),io.dataRead)
                datastate := 6.U
            }
            when(address === offset + 51.U && datastate === 6.U) {
                iv := Cat(iv(23,0),io.dataRead)
                datastate := 7.U
            }
            when(address === offset + 52.U && datastate === 7.U) {
                iv := Cat(iv(31,0),io.dataRead)
                datastate := 8.U
            }
            when(address === offset + 53.U && datastate === 8.U) {
                iv := Cat(iv(39,0),io.dataRead)
                datastate := 9.U
            }
            when(address === offset + 54.U && datastate === 9.U) {
                iv := Cat(iv(47,0),io.dataRead)
                datastate := 10.U
            }
            when(address === offset + 55.U && datastate === 10.U) {
                iv := Cat(iv(55,0),io.dataRead)
                datastate := 11.U
            }
            when(address === offset + 56.U && datastate === 11.U) {
                iv := Cat(iv(63,0),io.dataRead)
                datastate := 12.U
            }
            when(address === offset + 57.U && datastate === 12.U) {
                iv := Cat(iv(71,0),io.dataRead)
                datastate := 13.U
            }
            when(address === offset + 58.U && datastate === 13.U) {
                iv := Cat(iv(79,0),io.dataRead)
                datastate := 14.U
            }
            when(address === offset + 59.U && datastate === 14.U) {
                iv := Cat(iv(87,0),io.dataRead)
                datastate := 15.U
            }
            when(address === offset + 60.U) {
                ready := true.B
            }
        } .elsewhen(address === offset + 45.U) {
            packetLen := 0.U
            ready := true.B
        }

    } .elsewhen(io.encapType === 3.U) {
        when(address === offset + 0.U && datastate === 0.U) {
            packetLen := io.dataRead
            datastate := 1.U
        }
        when(address === offset + 1.U && datastate === 1.U) {
            packetLen := Cat(packetLen(7,0), io.dataRead - 16.U) //check correct Len
            datastate := 2.U
        }
        when(address === offset + 2.U && datastate === 2.U) {
            iv := io.dataRead
            datastate := 3.U
        }
        when(address === offset + 3.U && datastate === 3.U) {
            iv := Cat(iv(7,0), io.dataRead)
            datastate := 4.U
        }
        when(address === offset + 4.U && datastate === 4.U) {
            iv := Cat(iv(15,0), io.dataRead)
            datastate := 5.U
        }
        when(address === offset + 5.U && datastate === 5.U) {
            iv := Cat(iv(23,0), io.dataRead)
            datastate := 6.U
        }
        when(address === offset + 6.U && datastate === 6.U) {
            iv := Cat(iv(31,0), io.dataRead)
            datastate := 7.U
        }
        when(address === offset + 7.U && datastate === 7.U) {
            iv := Cat(iv(39,0), io.dataRead)
            datastate := 8.U
        }
        when(address === offset + 8.U && datastate === 8.U) {
            iv := Cat(iv(47,0), io.dataRead)
            datastate := 9.U
        }
        when(address === offset + 9.U && datastate === 9.U) {
            iv := Cat(iv(55,0), io.dataRead)
            datastate := 10.U
        }
        when(address === offset + 10.U && datastate === 10.U) {
            iv := Cat(iv(63,0), io.dataRead)
            datastate := 11.U
        }
        when(address === offset + 11.U && datastate === 11.U) {
            iv := Cat(iv(71,0), io.dataRead)
            datastate := 12.U
        }
        when(address === offset + 12.U && datastate === 12.U) {
            iv := Cat(iv(79,0), io.dataRead)
            datastate := 13.U
        }
        when(address === offset + 13.U && datastate === 13.U) {
            iv := Cat(iv(87,0), io.dataRead)
            datastate := 14.U
        }
        when(address === offset + 14.U) {
            ready := true.B
        }
    }
  }

  when(io.newPacket) { //reset values and save offset when new packet
    readReady := false.B
    nonADDone := false.B
    dataWriteDone := false.B
    readNonAD := false.B
    ready := false.B
    encrypt := false.B
    offset := io.addressIn
    datastate := 0.U
    state := idle //next state
  }

  switch(state) { //state machine
    is(idle) {
        when(io.start) {
            //set starting values
            byteCount := 15.U
            len := 0.U
            readReady := false.B
            
            when(nonADDone.asBool) { //if non authenticated additional data
                encrypt := address >= io.coff  + offset && address < packetLen + offset //boolean which defines partiel blocks by changing
                state := read //next state
            } .otherwise {
                nonADDone := true.B //only non AAD in the beginning
                state := writeNonAD //next state
            }
        }
    }

    is(writeNonAD) {
        when(address < io.aoff  + offset) { //while before authentication
            
            when(readNonAD.asBool) { //read and write without changing see top for field data saved to accelerator
                io.writeEnable := true.B
                io.dataWrite := block(0)
                io.addressOut := address + 32768.U
                address := address +1.U
                readNonAD := false.B
            } .otherwise {
                io.addressOut := address
                block(0) := io.dataRead
                readNonAD := true.B
            }
        } .otherwise { //when authentication begins
            readReady := false.B
            block(0) := 0.U //make sure wrong data is not sent to accelerator
            state := read //next state
        }
    }

    is(write) { //write state  writes down one block and reads next block
        io.writeEnable := true.B
        io.dataWrite := block(byteCount)
        io.addressOut := address + 32768.U
        address := address -1.U //writes backwards
        byteCount := byteCount +1.U

        when(byteCount === 15.U) { //next state
            address := address + len //return to address before writing
            dataWriteDone := 1.U
            state := done
        } .otherwise {
            state := write //repeat with next byte
        }
    }

    is(read) { //read state
        when(encrypt === (address >= io.coff  + offset && address < packetLen + offset)) { //if encrypt hasnt changed meaning not partiel block
            address := address +1.U
            block(byteCount) := io.dataRead
            byteCount := byteCount -1.U
            len := len + 1.U //count bytes read
            when(byteCount === 0.U) { //next state
                readReady := true.B //output read ready for accelerator
                state := done //next state
            } .otherwise {
                state := read //next state
            }
        } .otherwise { //fill block with 0's when partiel
            state := fill
        }
        
    }

    is(fill) { // fill 0's with block
        block := VecInit(
            (0 until 16).map { i =>
            Mux(i.U <= byteCount, 0.U(8.W), block(i))  // only zero indices <= byteCount
            }
        )
        readReady := true.B
        state := done //next state
    }

    is(done) { //done reading and writing (module waits here)
        when(dataWriteDone.asBool) { //when writing finished
            dataWriteDone := 0.U
            state := idle //start reading
        } .otherwise { //send output
            io.done := true.B
            io.output := block.asUInt
        }
        
        when(!io.start) { //hold output
            state := idle //next state
        } .elsewhen(io.writeStart) { //when a write signal is recived
            readReady := false.B
            byteCount := 15.U - io.lenIn //incase of partiel block
            
            when(io.addressIn =/= 0.U) { //incase accelerator overwrites address
                address := io.addressIn
            } .otherwise {
                address := address - 1.U
            }
            
            block := (io.input).asTypeOf(Vec(16, UInt(8.W))) //save input block
            state := write //next state
        }
    }
  }
}