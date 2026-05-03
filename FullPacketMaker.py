import random as rn
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
length = rn.randint(50,100)
#length = 150

def genBytes(length, n):
    length 
    length -= n
    
    if length < 0:
        print("Error: length")
        return
    return bytes(rn.randbytes(n)),length

def genPacket(encap_type : int, length : int, name : str, decrypt : str):
    with open("C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/test/scala/FullTestPackets.scala","a") as f:
        # packet ------------------------------------------------------
        
        decrypt == "true"
        
        typ = [rn.randint(0,1) for i in range(8)]
        if encap_type == 1:
            typ[5] = 1
        sp = typ[5]
        
        ivMask = rn.randbytes(12)
        sdk = rn.randbytes(32)

        if encap_type == 0:
            Aoff = 12
            if decrypt == "true":
                lenByte = (length + Aoff).to_bytes(2, byteorder="big")
            else:
                lenByte = (length + Aoff).to_bytes(2, byteorder="big")

            
            Coff = 40
            b1 = rn.randbytes(2)
            b2 = rn.randbytes(8)
            src,length = genBytes(length,4)
            dest,length = genBytes(length,4)
            if sp == 0:
                Coff -= 4
        elif encap_type == 1:
            Aoff = 8
            if decrypt == "true":
                lenByte = (length + Aoff).to_bytes(2, byteorder="big")
            else:
                lenByte = (length + Aoff).to_bytes(2, byteorder="big")
            Coff = 60
            b1 = rn.randbytes(4)
            b2 = rn.randbytes(2)
            src,length = genBytes(length,16)
            dest,length = genBytes(length,16)
            if sp == 0:
                Coff -= 4
        else:
            Aoff = 0
            Coff = 0

            print("Error: encap_type")

        b3,length = genBytes(length,4)

        length -= 1

        sdi,length = genBytes(length,3)

        typ = int(''.join(map(str, typ)), 2).to_bytes(1, byteorder="big")

        tsc,length = genBytes(length,8)

        aad = src + dest + b3 + typ + sdi 

        if sp == 1:
            ssi,length = genBytes(length,4)
            iv = ssi + tsc
            aad = aad + ssi + tsc
            print(f"{name}: ssi on")
        else:
            iv = src + tsc
            aad = aad + tsc
            print(f"{name}: ssi off")
            
        payload,length = genBytes(length,length)

        total = b1 + lenByte + b2 + aad + payload

        print(f"{name} length: ", len(total))

        # answer ------------------------------------------------------
        aesgcm = AESGCM(sdk)
        ciphertext = aesgcm.encrypt(bytes(x ^ y for x, y in zip(iv, ivMask)), payload, aad)

        answer = b1 + lenByte + b2 + aad + ciphertext

        f.write("\nobject " + name + " extends PacketData {\n")
        f.write(f'   val encap_type = {encap_type}\n')
        f.write(f'   val Aoff = {Aoff}\n')
        f.write(f'   val Coff = {Coff}\n') 
        f.write(f'   val IVMask = BigInt("{int.from_bytes(ivMask, byteorder="big")}",10)\n')
        f.write(f'   val SDK = BigInt("{int.from_bytes(sdk, byteorder="big")}",10)\n')
        f.write(f"   val decrypt = {decrypt}.B\n")
        f.write("   val packet = Array(\n")

        if decrypt == "true":
            print("writing cipertext in input")
            for idx,byte in enumerate(answer):
                f.write(f'       "h{hex(int.from_bytes(bytes([byte]), byteorder="big"))[2:]}".U(8.W), //{idx}\n')
        else:
            print("writing plaintext in input")
            for idx,byte in enumerate(total):
                f.write(f'       "h{hex(int.from_bytes(bytes([byte]), byteorder="big"))[2:]}".U(8.W), //{idx}\n')


        f.write("   )\n")
        f.write("}\n")
        f.write("object " + name + "Answers extends PacketAnswer {\n")
        f.write("   val packet = Array(\n")
        if not (decrypt == "true"):
            print("writing cipertext in output")
            for idx,byte in enumerate(answer):
                num = str(hex(int.from_bytes(bytes([byte]), byteorder="big")))[2:]
                if len(num) == 1:
                    num = "0" + num
                f.write(f'       "{num.upper()}", //{idx}\n')
        else:
            print("writing plaintext in output")
            for idx,byte in enumerate(total):
                num = str(hex(int.from_bytes(bytes([byte]), byteorder="big")))[2:]
                if len(num) == 1:
                    num = "0" + num
                f.write(f'       "{num.upper()}", //{idx}\n')
        f.write("   )\n")
        f.write("}\n")

f = open("C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/test/scala/FullTestPackets.scala","w")

f.write("""import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import java.util

import java.util
        
trait PacketData {
  val encap_type: Int
  val Aoff: Int
  val Coff: Int
  val IVMask: BigInt
  val SDK: BigInt
  val decrypt: Bool
  val packet: Array[chisel3.UInt]
}

trait PacketAnswer {
  val packet: Array[String]
}
""")
f.close()

# NistE4 packet ------------------------------------------------------
f = open("C:/Users/nikol/OneDrive/Documents/UNI/sem_6/Bach/AES-GCM_module/src/test/scala/FullTestPackets.scala","a")
f.write("object nistE4 extends PacketData {\n")

aad = """
3AD77BB4 0D7A3660 A89ECAF3 2466EF97
F5D3D585 03B9699D E785895A 96FDBAAF
43B1CD7F 598ECE23 881B00E3 ED030688
7B0C785E 27E8AD3F 82232071 04725DD4
"""

payload = """
D9313225 F88406E5 A55909C5 AFF5269A
86A7A953 1534F7DA 2E4C303D 8A318A72
1C3C0C95 95680953 2FCF0E24 49A6B525
B16AEDF5 AA0DE657 BA637B39 1AAFD255
"""

iv = "CAFEBABEFACEDBADDECAF888"

Aoff = 14
Coff = int(512/8) + Aoff

f.write(f'   val encap_type = {3}\n')
f.write(f'   val Aoff = {Aoff}\n')
f.write(f'   val Coff = {Coff}\n')
f.write(f'   val IVMask = BigInt("{0}",10)\n')
f.write(f'   val SDK = BigInt("FEFFE9928665731C6D6A8F9467308308FEFFE9928665731C6D6A8F9467308308",16)\n')
f.write( "   val decrypt = false.B\n")

f.write("   val packet = Array(\n")

length = int(512*2/8) + Aoff

length = str(hex(length +16))[2:]
if len(length) == 1:
    length = "0" + length

length = "00"+length

total = length + iv + aad + payload
total = total.replace("\n","")
total = total.replace(" ","")

for idx,byte in enumerate(total):
    if idx % 2 == 0:
        f.write(f'       "h{byte}')
    else:
        f.write(f'{byte}".U(8.W), //{int(idx/2)}\n')
f.write("   )\n")

f.write("}\n")

print("nistE4 length: ", len(total)/2)

# NistE4 asnwer ------------------------------------------------------
f.write("""object nistE4Answers extends PacketAnswer {\n""")
f.write("   val packet = Array(\n")

ciphertext = """
522DC1F0 99567D07 F47F37A3 2A84427D
643A8CDC BFE5C0C9 7598A2BD 2555D1AA
8CB08E48 590DBB3D A7B08B10 56828838
C5F61E63 93BA7A0A BCC9F662 898015AD
"""
tag = """
C06D76F3 1930FEF3 7ACAE23E D465AE62
"""


answer = length + iv + aad + ciphertext + tag
answer = answer.replace("\n","")
answer = answer.replace(" ","").upper()


for idx,byte in enumerate(answer):
    if idx % 2 == 0:
        f.write(f'       "{byte}')
    else:
        f.write(f'{byte}",  //{int(idx/2)}\n')

f.write("   )\n")
f.write("}\n")

# NistE5 packet ------------------------------------------------------
f.write("object nistE5 extends PacketData {\n")

aad = """
3AD77BB4 0D7A3660 A89ECAF3 2466EF97
F5D3D585
"""

payload = """
D9313225 F88406E5 A55909C5 AFF5269A
86A7A953 1534F7DA 2E4C303D 8A318A72
1C3C0C95 95680953 2FCF0E24 49A6B525
B16AEDF5 AA0DE657 BA637B39 
"""

iv = "CAFEBABEFACEDBADDECAF888"

Aoff = 14
Coff = int(160/8) + Aoff

total = iv + aad + payload
total = total.replace("\n","")
total = total.replace(" ","")

length = int(len(total)/2 +2)

length = str(hex(length +16))[2:]
while len(length) < 4:
    length = "0" + length

total = length + total

f.write(f'   val encap_type = {3}\n')
f.write(f'   val Aoff = {Aoff}\n')
f.write(f'   val Coff = {Coff}\n')
f.write(f'   val IVMask = BigInt("{0}",10)\n')
f.write(f'   val SDK = BigInt("FEFFE9928665731C6D6A8F9467308308FEFFE9928665731C6D6A8F9467308308",16)\n')
f.write( "   val decrypt = false.B\n")

f.write("   val packet = Array(\n")

for idx,byte in enumerate(total):
    if idx % 2 == 0:
        f.write(f'       "h{byte}')
    else:
        f.write(f'{byte}".U(8.W), //{int(idx/2)}\n')
f.write("   )\n")

f.write("}\n")

print("nistE5 length: ", len(total)/2)

# NistE5 answer ------------------------------------------------------
f.write("""object nistE5Answers extends PacketAnswer {\n""")
f.write("   val packet = Array(\n")

ciphertext = """
522DC1F0 99567D07 F47F37A3 2A84427D
643A8CDC BFE5C0C9 7598A2BD 2555D1AA
8CB08E48 590DBB3D A7B08B10 56828838
C5F61E63 93BA7A0A BCC9F662
"""
tag = """
E097195F 4532DA89 5FB917A5 A55C6AA0
"""


answer = length + iv + aad + ciphertext + tag
answer = answer.replace("\n","")
answer = answer.replace(" ","").upper()


for idx,byte in enumerate(answer):
    if idx % 2 == 0:
        f.write(f'       "{byte}')
    else:
        f.write(f'{byte}",  //{int(idx/2)}\n')

f.write("   )\n")
f.write("}\n")

# NistE5D packet ------------------------------------------------------
f.write("object nistE5D extends PacketData {\n")

aad = """
3AD77BB4 0D7A3660 A89ECAF3 2466EF97
F5D3D585
"""

payload = """
522DC1F0 99567D07 F47F37A3 2A84427D
643A8CDC BFE5C0C9 7598A2BD 2555D1AA
8CB08E48 590DBB3D A7B08B10 56828838
C5F61E63 93BA7A0A BCC9F662 
E097195F 4532DA89 5FB917A5 A55C6AA0
"""

iv = "CAFEBABEFACEDBADDECAF888"

Aoff = 14
Coff = int(160/8) + Aoff

total = iv + aad + payload
total = total.replace("\n","")
total = total.replace(" ","")

length = int(len(total)/2 +2-16)

length = str(hex(length +16))[2:]
while len(length) < 4:
    length = "0" + length

total = length + total

f.write(f'   val encap_type = {3}\n')
f.write(f'   val Aoff = {Aoff}\n')
f.write(f'   val Coff = {Coff}\n')
f.write(f'   val IVMask = BigInt("{0}",10)\n')
f.write(f'   val SDK = BigInt("FEFFE9928665731C6D6A8F9467308308FEFFE9928665731C6D6A8F9467308308",16)\n')
f.write( "   val decrypt = true.B\n")

f.write("   val packet = Array(\n")

for idx,byte in enumerate(total):
    if idx % 2 == 0:
        f.write(f'       "h{byte}')
    else:
        f.write(f'{byte}".U(8.W), //{int(idx/2)}\n')
f.write("   )\n")

f.write("}\n")

print("nistE5 length: ", len(total)/2)

# NistE5D answer ------------------------------------------------------
f.write("""object nistE5DAnswers extends PacketAnswer {\n""")
f.write("   val packet = Array(\n")

ciphertext = """
D9313225 F88406E5 A55909C5 AFF5269A
86A7A953 1534F7DA 2E4C303D 8A318A72
1C3C0C95 95680953 2FCF0E24 49A6B525
B16AEDF5 AA0DE657 BA637B39
"""
tag = """

"""


answer = length + iv + aad + ciphertext + tag
answer = answer.replace("\n","")
answer = answer.replace(" ","").upper()


for idx,byte in enumerate(answer):
    if idx % 2 == 0:
        f.write(f'       "{byte}')
    else:
        f.write(f'{byte}",  //{int(idx/2)}\n')

f.write("   )\n")
f.write("}\n")


f.close()
auth = ["false", "true"]
for i in range(1,11):
    genPacket(rn.randint(0,1),rn.randint(200,400),"TP" + f"{i}",auth[1])

genPacket(1,rn.randint(70,100),"IPv4","false")

genPacket(1,rn.randint(70,100),"IPv6","false")

genPacket(0,rn.randint(70,100),"IPv4D","true")

genPacket(1,rn.randint(70,100),"IPv6D","true")


