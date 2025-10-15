import os
from skimage.metrics import structural_similarity as ssim
from skimage.metrics import peak_signal_noise_ratio as psnr
from skimage.color import rgb2gray
from skimage import io, img_as_float
import numpy as np
import pandas as pd
import re



def parse_filename(filename):

    match = re.match(r"watermarked(.*?)On(.*)\.png", filename)
    if match:
        image = match.group(1)
        channel = match.group(2)
        return image, channel
    return None, None

def calculateSimValues(orig, watermarked):
    psnr_val = psnr(orig, watermarked, data_range=1.0)
    ssim_val, _ = ssim(orig, watermarked, channel_axis=-1, full=True, data_range=1.0)
    return round(psnr_val, 3), round(ssim_val, 3)

def to_gray(img):
    if img.ndim == 3:  # RGB oder RGBA
        return rgb2gray(img)
    return img  # schon Grau

def calculateSimInFolder(folder):
    orig_images = {
        "Lena": img_as_float(io.imread("E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\lena_color256x256.bmp")),
        "Plane": img_as_float(io.imread("src/jvmMain/resources/benchmarking/image/Cover/plane 512x512.png")),
        "Pepper": img_as_float(io.imread("src/jvmMain/resources/benchmarking/image/Cover/peppers512x512.tiff"))
    }
    orig_gray_images = {name: rgb2gray(img) for name, img in orig_images.items()}

    results = []

    for fname in os.listdir(folder):
        if "Recovered" in fname:
            continue
        if "coverGray" in fname:
            continue

        img_name, channel = parse_filename(fname)
        if img_name is None or channel is None:
            continue
        

        test_img = img_as_float(io.imread(os.path.join(folder, fname)))

        if len(test_img.shape)==2:
            orig_img = orig_gray_images.get(img_name)
            psnr_val, ssim_val = calculateSimValues(orig_img, test_img)
        else:
            orig_img = orig_images.get(img_name)
            psnr_val, ssim_val = calculateSimValues(orig_img, test_img)

        results.append({
            "Image": img_name,
            "Channel": channel,
            "PSNR": psnr_val,
            "SSIM": ssim_val
        })
        
    df = pd.DataFrame(results)

    # Pivot, damit es wie Tabelle aussieht:
    table_psnr = df.pivot(index="Image", columns="Channel", values="PSNR")
    table_ssim = df.pivot(index="Image", columns="Channel", values="SSIM")

    # Zusammenführen: zwei Tabellen übereinander
    final_table = pd.concat([table_psnr, table_ssim], keys=["PSNR", "SSIM"])

    print(final_table)

    # Falls speichern gewünscht:
    final_table.to_csv(f"{folder}/metrics_table.csv")



#for DCT
#folder = "src/jvmMain/resources/benchmarking/image/DCT/testArnlodColorDCT"
#calculateSimInFolder(folder)
#for DFT DCT Hamidi
#folder = "src/jvmMain/resources/benchmarking/image/DFT/testHamidiColorDFT"
#calculateSimInFolder(folder)
#for DWT Jia
folder = "src/jvmMain/resources/benchmarking/image/DWT/testJiaBinary"
calculateSimInFolder(folder)