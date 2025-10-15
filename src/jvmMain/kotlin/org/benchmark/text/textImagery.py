import base64
import sys
from PIL import Image, ImageDraw, ImageFont
import numpy as np
#import pandas as pd
import cv2
#from tqdm import tqdm
import os

def text_to_image_dynamic(text, font_size=8, padding=10, char=None, img=None, outputPath=None):
    lines = text.splitlines()

    try:
        font = ImageFont.truetype("DejaVuSansMono.ttf", font_size)
        #font = ImageFont.truetype("arial.ttf", font_size)
    except:
        font = ImageFont.load_default()

    if char is None or img is None:
        bbox = font.getbbox("A")
        char_width = bbox[2] - bbox[0]
        char_height = bbox[3] - bbox[1]

        # calculate img size
        max_line_length = max(len(line) for line in lines) if lines else 1
        num_lines = len(lines)

        img_width = char_width * max_line_length + 2 * padding
        img_height = char_height * num_lines + 2 * padding

        # max img size 4K
        if img_width > 4096*4:
            img_width = 4096*4
        if img_height > 2160*5:
            img_height = 2160*5

        charShape = (char_width, char_height)
        imgShape = (img_width, img_height)
    else:
        char_width, char_height = char
        img_width, img_height = img
        charShape = char
        imgShape = img

    # generate img
    img_out = Image.new("RGB", (img_width, img_height), "white")
    draw = ImageDraw.Draw(img_out)

    y = padding
    #for line in tqdm(lines, desc="Rendering text to image", position=1):
    for line in lines:
        draw.text((padding, y), line, fill="black", font=font)
        y += char_height + 2
        if y > img_height - padding:  # wenn größer -> abschneiden
            break

    if outputPath is None:
        output = "src/jvmMain/resources/imageInterim/temp.png"
    else:
        output = outputPath

    img_out.save(output, format="PNG")
    return output


def image_to_gray_array(image):
    # Pillow-Image in Graustufen + NumPy Array
    return cv2.cvtColor(np.array(image), cv2.COLOR_RGB2GRAY)

def calculate_psnr(x,y,max_intensity=1.0):
    mse = np.mean((x-y)**2)
    psnr = 10 * np.log10((max_intensity ** 2) / mse)
    return np.round(psnr,3)




def main():
    """
    inputPath = "RTpcV29ya3NwYWNlIEphdmFcd2Fzc2VyXHNyY1xqdm1NYWluXHJlc291cmNlc1xiZW5jaG1hcmtpbmdcdGV4dFxzbm93X2NvdmVyX2xvcmVtXzZfNl93YXRlcm1hcmtlZC50eHQ="
    outputPath= "RTpcV29ya3NwYWNlIEphdmFcd2Fzc2VyXHNyY1xqdm1NYWluXHJlc291cmNlc1xiZW5jaG1hcmtpbmdcdGV4dFxzbm93X2NvdmVyX2xvcmVtXzZfNl93YXRlcm1hcmtlZC5wbmc="
    input_path = base64.b64decode(inputPath).decode('utf-8')
    output_path = base64.b64decode(outputPath).decode('utf-8')
    text = open(input_path, "r").read()
    result = text_to_image_dynamic(text, outputPath=output_path)
    print(result)
    return
    """
    
    
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        try:
            # first token = attack, secound token = base64 path
            parts = line.split(" ", 1)
            if len(parts) == 1:
                if parts[0].lower() == "exit":
                    print("EXITING", flush=True)
                    break
            if len(parts) != 2:
                print("ERROR|bad request", flush=True)
                continue
            path_in_b64 = parts[0]
            path_out_b64 = parts[1]
            input_path = base64.b64decode(path_in_b64).decode('utf-8')
            output_path = base64.b64decode(path_out_b64).decode('utf-8')
            
            text = open(input_path, "r", encoding="utf-8").read()
            result = text_to_image_dynamic(text, outputPath=output_path)
            print(result, flush=True)
        except Exception as e:
            print(f"ERROR|{str(e)}", flush=True)
            
if __name__ == "__main__":
    main()