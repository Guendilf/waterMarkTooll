import zlib
from pdfrw import PdfReader, PdfWriter
import re
import traceback
import sys
#Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser

"""
implementation of https://www.scientific.net/AMM.392.1006.pdf
A Blind Digital Watermarking for PDF Document
by CHEN Qing, HU Qi Wen, FENG Shao Kun and FU Ze from 2013

h0 and h1 are the kerning factors for the TJ operator. The values must be between 0 and 0.5 pounds.
"""
h0 = 0.1
h1 = 0.2
f_identifier_key = "01001001" #8 bits long (key = 329 = 1 0100 1001)
f_identifier_clear = "10001111" #8 bits long

"""
    Converts a string to its binary representation in ANSI format.
    Returns: 
        list of '0's and '1's 
"""
def string_to_binary_ansi(input_string):
    # Konvertiere jeden Charakter im String in seinen ANSI-Binärwert ohne Leerzeichen
    binary_list = [format(ord(char), '08b') for char in input_string]
    binary_string = ''.join(binary_list)
    return list(binary_string)

"""
    Converts a list of binary values (as '0's and '1's) to a string in ANSI format.
    Returns: 
        string representation of the binary values"""
def binary_to_string_ansi(binary_list):
    # Konvertiere eine Liste von Binärwerten in einen String
    binary_string = ''.join(binary_list)
    # Teile den Binärstring in 8-Bit-Blöcke und konvertiere sie in ASCII-Zeichen
    characters = [chr(int(binary_string[i:i+8], 2)) for i in range(0, len(binary_string), 8)]
    return ''.join(characters)

"""
    Validates the kerning factors for the TJ operator.
    Args:
        zeroEmbedded (float): number of embeeded '0' bits in this row.
        oneEmbedded (float): number of embeeded '1' bits in this row.
    Returns:
        float: the horizontal displacment in this row
"""
def horizontalDisplacment(zeroEmbedded, oneEmbedded):
    return h0*zeroEmbedded/2 + (-h0)*zeroEmbedded/2 + h1*oneEmbedded/2 + (-h1)*oneEmbedded/2

"""
    Encrypts the watermark using a cyclic encryption method with a given key.
    Args:
        watermark_bin (list): binary representation of the watermark as a list of '0's and '1's.
        key_bin (list): binary representation of the key as a list of '0's and '1's.
    Returns:
        list: encrypted watermark as a list of '0's and '1's.
"""
def cyclic_encryption(watermark_bin, key_bin):
    encrypted_watermark = []
    key_length = len(key_bin)

    for i in range(len(watermark_bin)):
        # xor between watermark bit and key bit
        x_i = int(watermark_bin[i]) ^ int(key_bin[i % key_length])
        encrypted_watermark.append(str(x_i))

    return encrypted_watermark

"""
    Decrypts the encrypted watermark using a cyclic decryption method with a given key.
    Args:
        encrypted_watermark (list): encrypted watermark as a list of '0's and '1's.
        key_bin (list): binary representation of the key as a list of '0's and '1's.
    Returns:
        list: decrypted watermark as a list of '0's and '1's.
"""
def cyclic_decryption(encrypted_watermark, key_bin):
    decrypted_watermark = []
    key_length = len(key_bin)

    for i in range(len(encrypted_watermark)):
        # XOR-Operation zwischen dem aktuellen Bit des verschlüsselten Wasserzeichens und dem entsprechenden Bit des Schlüssels
        w_i = int(encrypted_watermark[i]) ^ int(key_bin[i % key_length])
        decrypted_watermark.append(str(w_i))

    return decrypted_watermark

"""
    Prepears the PDF by grouping the glyphs in the TJ operator. One glyph consists of 4 characters. Most commenly used across all fonts.
    Args:
        reader (PdfReader): the PdfReader object containing the PDF to be prepared.
    Returns:
        PdfReader: the modified PdfReader object with the TJ operator adjusted.
"""
def preparePDF(reader):
    for page in reader.pages:
        contents = page['/Contents']

        if contents and hasattr(contents, 'stream'):
            compressed_stream_data = contents.stream

            try:
                #decode stream with (zlib-FlateDecode)
                stream_data = zlib.decompress(compressed_stream_data.encode('latin1')).decode('latin1')

                modified_stream = []
                for line in stream_data.split("\n"):

                    if "TJ" in line:  # only TJ operator lines are modified
                        start = line.find("[")
                        end = line.find("] TJ")

                        if start != -1 and end != -1:
                            original_content = line[start + 1:end]  # Extrahiere Inhalt zwischen [ ]

                            # split between <...> and numbers
                            parts = re.findall(r'<[^>]+>|[^<]+', original_content)

                            updated_parts = []

                            for i, part in enumerate(parts):
                                hex_value_or_number = part[0]  # hex value or number
                                if hex_value_or_number.startswith("<"):
                                    content = part[1:-1]
                                    if len(content)%4==0 and len(content)>4:
                                        for i in range(0, len(content), 4):
                                            updated_parts.append(f"<{content[i:i+4]}>")
                                            if i + 4 < len(content): #if not last element
                                                updated_parts.append("0")
                                    else:
                                        updated_parts.append(part)
                                else:
                                    updated_parts.append(part)

                            modified_line = "[" + "".join(updated_parts) + "] TJ"
                            modified_stream.append(modified_line)

                        else:
                            modified_stream.append(line)

                    else:
                        modified_stream.append(line)  # line without TJ operator remains unchanged

                modified_stream_data = "\n".join(modified_stream)
                # compress the modified stream back
                compressed_modified_stream = zlib.compress(modified_stream_data.encode('latin1'))

                contents.stream = compressed_modified_stream.decode('latin1')

            except Exception as e:
                print(f"Fehler beim Dekomprimieren oder Bearbeiten des Streams: {e}")
                traceback.print_exc()
    return reader


"""
    Change the TJ Operator in the PDF stream with different Kerning between chars
    implementation follows: https://www.scientific.net/AMM.392.1006.pdf "A Blind Digital Watermarking for PDF Document"
    Lines without Hexvalues are ignored
    Bit has to be embedded in one line -> no embedding across multiple lines
    Grouping two chars together: split glyphs to a length of 4 (it should be font depending)
    Args:
        stream_data (str): one page of the PDF stream data as a string.
        watermark (list): watermark bits as a list of '0's and '1's to be embedded.
    Returns:
        tuple: leftover watermark bits and modified stream data as a string.
"""
def encodePDF(stream_data, watermark):
    modified_stream = []
    watermark_embedded = False
    if len(watermark) == 0:
        watermark_embedded = True  # no watermark to embed, so we can skip the embedding process
    bitEmbed = 0
    linien = 0
    eingebettet = 0

    for line in stream_data.split("\n"):
        if "TJ" in line and not watermark_embedded:  #only TJ operator lines are modified
            linien += 1
            #print(f"Original: {line}")
            # Extrahiere die Inhalte vor TJ (z.B., [<...>] TJ)
            start = line.find("[")
            end = line.find("] TJ")

            if start != -1 and end != -1:
                original_content = line[start + 1:end]  # Extrahiere Inhalt zwischen [ ]

                # Beispiel: Zerlege Hex-Daten oder interpretiere Zahlenwerte
                parts = re.findall(r'<[^>]+>|[^<]+', original_content)
                if parts == ['( )']:
                    continue

                updated_parts = []
                skip = False

                for i, part in enumerate(parts):

                    if watermark == list("01001101011000010111100001101001011011010110100101101100011010010110000101101110"):
                        pass

                    if len(watermark)==0 and bitEmbed == 0:
                        if not watermark_embedded:
                            print(f"Whole watermark embedded")
                        watermark_embedded = True
                        updated_parts.append(part)
                        continue

                    hex_value_or_number = part[0]  # Nimm entweder den Hex-Wert oder die Zahl
                    if bitEmbed == 0:
                        first_bit = watermark.pop(0)
                        eingebettet += 1
                        if first_bit == '0':
                            bitEmbed = h0  #-> because H0 = 0.1
                        else:
                            bitEmbed = h1 # -> because H1 = 0.2

                    if i == 0:
                        #kerning before the first glyph
                        if hex_value_or_number.startswith("<"):
                            updated_parts.append(str(bitEmbed))
                            updated_parts.append(part)
                            bitEmbed *= -1
                        else:
                            updated_parts.append( str(float(part)+bitEmbed) )
                            bitEmbed *= -1
                            skip = True

                    elif hex_value_or_number.startswith("<"):
                        if skip:
                            skip = False
                            updated_parts.append(part)
                        else:
                            #TODO: nicht ausgeführt
                            #print(updated_parts[-1])
                            #print(type(updated_parts[-1]))
                            #print(bitEmbed)
                            #updated_parts[-1] = str(float(updated_parts[-1]) + bitEmbed)
                            #bitEmbed *= -1
                            #updated_parts.append(part)
                            exit(-1)

                    else: #int-value in stream
                        if bitEmbed != 0:
                            updated_parts.append( str(float(part)+bitEmbed) )
                            skip = True
                            if bitEmbed < 0:
                                bitEmbed = 0
                            else:
                                bitEmbed *= -1
                        else: updated_parts.append(part)

                if bitEmbed != 0:
                    if bitEmbed < 0:
                        updated_parts.append(str(bitEmbed))
                        bitEmbed = 0
                    else:
                        #add the deleted watermark bit back (no encoding of a bit between two lines)
                        if bitEmbed == h0:
                            watermark.insert(0,'0')
                        else:
                            watermark.insert(0,'1')

                modified_line = "[" + "".join(updated_parts) + "] TJ"
                modified_stream.append(modified_line)

            else:
                modified_stream.append(line)

        else:
            modified_stream.append(line)  #line without TJ operator remains unchanged

    return watermark, "\n".join(modified_stream)

"""
    Extract a watermark from a PDF file based on the shifts in the TJ operator.
    Args:
        filepath (str): absolute filepath of the PDF file.
    Returns:
        str: binary string of the extracted watermark.
"""
def decode(filepath):
    reader = PdfReader(filepath)
    binary_watermark = ""  # Hier speichern wir den Binärstring des Wasserzeichens

    for page in reader.pages:
        contents = page['/Contents']

        if contents and hasattr(contents, 'stream'):
            compressed_stream_data = contents.stream

            try:
                # Dekodiere den Stream (zlib-FlateDecode)
                stream_data = zlib.decompress(compressed_stream_data.encode('latin1')).decode('latin1')

                # Suche nach Zeilen mit TJ-Operatoren
                for line in stream_data.split("\n"):
                    if "TJ" in line:  # Nur Zeilen mit dem TJ-Operator bearbeiten
                        start = line.find("[")
                        end = line.find("] TJ")

                        if start != -1 and end != -1:
                            original_content = line[start + 1:end]  # Extrahiere Inhalt zwischen [ ]

                            # Extrahiere alle numerischen Werte (Verschiebungen)
                            parts = original_content.split()
                            parts = re.findall(r'<[^>]+>|[^<]+', original_content)
                            tmp = list()
                            for part in parts:
                                try:

                                    if "100011110000000001010000" in binary_watermark:
                                        pass

                                    value = float(part)
                                    tmp.append(value)

                                    if len(tmp)==2:
                                        first = int( str(tmp[0]).split(".")[1] )
                                        if tmp[0] < 0: #the first kerning value is negativ and is transformed to positive with 10 - value
                                            first = 10 - first
                                        secound = int( str(tmp[1]).split(".")[1] )
                                        if tmp[1] < 0: #the secound kerning value is negativ and is transformed to positive with 10 - value
                                            secound = 10 - secound
                                        if first + secound != 10:
                                            tmp.clear()
                                            raise ValueError(f"kerning factor is not identical 0.{first} and 0.{secound} = {first + secound}")

                                        if first == int(h0*10) or first == 10-int(h0*10): #encoded as 0 -> because H0 = 0.1
                                            binary_watermark += "0"
                                        elif first == int(h1*10) or first == 10-int(h1*10): #encoded as 1 -> because H1 = 0.2
                                            binary_watermark += "1"
                                        else:
                                            pass
                                        tmp.clear()
                                except ValueError as e:
                                    error = str(e)
                                    if "<" in error: pass
                                    else:
                                        #print("Fehlermeldung:", error)
                                        pass
                                    #traceback.print_exc()

            except Exception as e:
                print(f"Fehler beim Dekomprimieren oder Bearbeiten des Streams: {e}")

    return binary_watermark



def encode_all_pages(pdfFilePath, watermark, repeat):
    # Lese die PDF-Datei ein und modifiziere den Content-Stream
    reader = PdfReader(pdfFilePath)
    #watermark = string_to_binary_ansi(watermark)
    reader = preparePDF(reader)
    origWatermark = watermark.copy()

    for page in reader.pages:
        contents = page['/Contents']

        if contents and hasattr(contents, 'stream'):
            compressed_stream_data = contents.stream

            try:
                #decode stream with (zlib-FlateDecode)
                stream_data = zlib.decompress(compressed_stream_data.encode('latin1')).decode('latin1')

                watermark, modified_stream_data = encodePDF(stream_data, watermark)
                if len(watermark) == 0 and repeat > 0:
                    watermark = origWatermark
                    repeat -= 1

                # compress the modified stream back
                compressed_modified_stream = zlib.compress(modified_stream_data.encode('latin1'))

                contents.stream = compressed_modified_stream.decode('latin1')

            except Exception as e:
                print(f"Fehler beim Dekomprimieren oder Bearbeiten des Streams: {e}")
                traceback.print_exc()

    #outputPath = "src/main/resources/watermarkedFromPython.pdf"
    directory = pdfFilePath.rsplit('/', 1)[0]
    filename = pdfFilePath.rsplit('/', 1)[1]
    name, extension = filename.rsplit('.', 1)
    outputPath = f"{directory}/{name}_watermarked.{extension}"

    PdfWriter(outputPath, trailer=reader).write()
    #print("PDF successful watermarked under: ", outputPath)
    return outputPath

"""
    Called from kotlin to handle the encoding and decoding of watermarks in a PDF file.
    Args:
        pdfFilePath (str): absolute path to the PDF file.
        watermark (str): watermark text to be embedded, None for extraction; default: None.
        key (str): optional encryption key for the watermark; default: None.
        repeat (int): number of times to repeat the watermark embedding; default: 0.
    Returns:
        str: path to the watermarked PDF file or the extracted watermark text.
"""
def kotlinController (pdfFilePath, watermark=None, key=None, repeat=0):
    # generate the watermark
    if watermark and len(watermark) >= 0:
        if key:
            encrypt = cyclic_encryption(string_to_binary_ansi(watermark), string_to_binary_ansi(str(key)))
            length_N = format(len(encrypt), '016b')
            watermark = list(f_identifier_key)
            watermark.extend(list(length_N))
            watermark.extend(encrypt)
        else:
            clearWatermark = string_to_binary_ansi(watermark)
            length_N = format(len(clearWatermark), '016b')
            watermark = list(f_identifier_clear)
            watermark.extend(length_N)
            watermark.extend(clearWatermark)
        output = encode_all_pages(pdfFilePath, watermark, repeat)

    # extract the watermark
    else:
        reconBinaryWatermark = decode(pdfFilePath)
        ident = reconBinaryWatermark[:8]
        encryptedWatermark = reconBinaryWatermark[24:]
        if ident == f_identifier_key:
            if key:
                output = cyclic_decryption(encryptedWatermark, string_to_binary_ansi(str(key))) #reconBinaryEncryptedWatermark
            else:
                print("No key provided for decryption!")
                output = encryptedWatermark
        elif ident == f_identifier_clear:
            output = encryptedWatermark
        else:
            error = string_to_binary_ansi("Unkown identifier!")
            print(error)
            output = encryptedWatermark
        output = binary_to_string_ansi(output)
        #stringOutput =  "".join([chr(int(output[i:i+8], 2)) for i in range(0, len(output), 8)])

    return("final:"+output)

if __name__ == '__main__':
    filePath = None
    watermark = None
    key = None
    repeat = None
    if len(sys.argv) < 2 or len(sys.argv) > 5:
        print("Usage: encoder.py <pdfFilePath> <watermark> <key> <repeat>")
        exit(1)
    elif len(sys.argv) == 2:
        filePath = sys.argv[1]
    elif len(sys.argv) == 3:
        filePath = sys.argv[1]
        watermark = sys.argv[2]
        if watermark == "" or watermark == "None" or watermark == "null":
            watermark = None
    elif len(sys.argv) == 4:
        filePath = sys.argv[1]
        watermark = sys.argv[2]
        key = sys.argv[3]
        if watermark == "" or watermark == "None" or watermark == "null":
            watermark = None
        if key == "" or key == "None" or key == "null":
            key = None
    elif len(sys.argv) == 5:
        filePath = sys.argv[1]
        watermark = sys.argv[2]
        key = sys.argv[3]
        repeat = sys.argv[4]
        if watermark == "" or watermark == "None" or watermark == "null":
            watermark = None
        if key == "" or key == "None" or key == "null":
            key = None
        if repeat == "" or repeat == "None" or repeat == "null":
            repeat = 0
        else:
            repeat = int(repeat)
    else:
        print("Something went wrong! Usage: encoder.py <pdfFilePath> <watermark> <key> <repeat>")
        exit(1)
    result = kotlinController(filePath, watermark, key, repeat)
    print(result)

    """
    pdfFilePath = "src/main/resources/CoverTextFullFormated.pdf"
    watermark = "Maximilian"
    key = 123
    repeat = 0


    #test every if case in kotlinController
    outputfile = kotlinController(pdfFilePath, watermark, key, repeat) #encode with key
    print(f"MAIN (file): {outputfile}")
    recon = kotlinController(outputfile, None, key, repeat) #decode with key
    print(f"MAIN ({watermark}): {recon}")
    print()
    recon = kotlinController(outputfile, None, None, repeat) #decode with key but not given
    print(f"MAIN (error): {recon}")
    print()
    print()
    outputfile = kotlinController(pdfFilePath, watermark, "", repeat) #encode without key
    print(f"MAIN (file): {outputfile}")
    recon = kotlinController(outputfile, None, "", repeat) #decode without key
    print(f"MAIN ({watermark}): {recon}")
    print()
    recon = kotlinController(outputfile, None, key, repeat) #decode without key but give key
    print(f"MAIN ({watermark}): {recon}")
    exit(0)
    

    #test encoding and decoding methode
    watermarkBit = string_to_binary_ansi(watermark)

    embedd = encode_all_pages(pdfFilePath, watermarkBit, repeat)
    print(f"Watermark embedded in: {embedd}")

    reconBinaryWatermark = decode(embedd)
    print(reconBinaryWatermark)


    originBinaryWatermark = string_to_binary_ansi(watermark)
    print(f"soll:    {''.join(originBinaryWatermark)}")
    print(f"decoded: {reconBinaryWatermark}")
    print(f"= {binary_to_string_ansi(reconBinaryWatermark)}")

    # Binärstring zurückgeben und als String interpretieren (ANSI Standard)
    result_string_watermark = "".join([chr(int(reconBinaryWatermark[i:i+8], 2))
                                       for i in range(0, len(reconBinaryWatermark), 8)])

    print(f"Das Wasserzeichen ist: {result_string_watermark}")
    #"""

