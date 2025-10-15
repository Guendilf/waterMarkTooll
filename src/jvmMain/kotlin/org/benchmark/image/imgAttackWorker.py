

import base64
import os
import random
import sys
import cv2
from PIL import Image
import numpy as np
from scipy import ndimage
from scipy.ndimage import uniform_filter
from scipy.ndimage import rotate
from scipy.ndimage import median_filter as mf
from scipy.signal import wiener

"""
def add_gaus_noise(image, noise_level=0.1):
    noisy_image = image + noise_level * np.random.randn(*image.shape)
    noisy_image = np.clip(noisy_image, 0, 1)  # Ensure values are within [0, 1]
    return noisy_image

def add_gaus_noise_snr(image, snr_db=20):
    #image values between 0, 1
    signal_power = np.mean(image ** 2)
    snr_linear = 10 ** (snr_db / 10)
    noise_power = signal_power / snr_linear
    noise = np.random.normal(0, np.sqrt(noise_power), image.shape)
    noisy_image = image + noise
    noisy_image = np.clip(noisy_image, 0, 1)
    return noisy_image

def add_salt_and_pepper_noise(image, salt_prob=0.03, pepper_prob=0.03):
    noisy_image = np.copy(image)
    total_pixels = image.size
    num_salt = np.ceil(salt_prob * total_pixels)
    num_pepper = np.ceil(pepper_prob * total_pixels)

    #salt = white pixels
    coords = [np.random.randint(0, i - 1, int(num_salt)) for i in image.shape]
    noisy_image[tuple(coords)] = 1

    #pepper = black pixels
    coords = [np.random.randint(0, i - 1, int(num_pepper)) for i in image.shape]
    noisy_image[tuple(coords)] = 0
    return noisy_image

def lowpass_filter(image, kernel_size=3):
    return uniform_filter(image, size=kernel_size)

def highpass_filter(image, kernel_size=3):
    lowpass = lowpass_filter(image, kernel_size)
    return image - lowpass

def median_filter(image, kernel_size=3):
    return mf(image, size=kernel_size)

def wiener_filter(image, mysize=3, noise=None):
    return wiener(image, mysize=mysize, noise=noise)

def rotate_image(image, angle, reshape=False):
    return rotate(image, angle, reshape=reshape, order=1)

def resize(image, scale):
    #if scale == 1:
    #    return image
    h, w = image.shape[:2]
    #new_size = (int(w * scale), int(h * scale))
    #img_pil = Image.fromarray((image * 255).astype(np.uint8))
    #img_resized = img_pil.resize(new_size, Image.BICUBIC)
    
    img_resized = cv2.resize(img, (int(h*scale), int(w*scale)), interpolation=cv2.INTER_CUBIC)
    return np.array(img_resized) / 255.0 

def crop(image, startPoint, endPoint):
    img = np.copy(image)
    x1, y1 = startPoint
    x2, y2 = endPoint
    img[y1:y2, x1:x2, :] = 1.0  # Weiß für RGB
    return img

def load_img(path, gray=False):
    flag = cv2.IMREAD_GRAYSCALE if gray else cv2.IMREAD_COLOR
    return cv2.imread(path, flag)

def saveAsPng(img, path):
    img_uint8 = (img * 255).astype(np.uint8)
    Image.fromarray(img_uint8).save(path, format='PNG')
"""

def load_image_as_float(input_path):
    img = Image.open(input_path).convert("RGB")
    arr = np.array(img).astype(np.float32) / 255.0
    return arr
    


def float_to_uint8_image(arr):
    arr_clipped = np.clip(arr, 0.0, 1.0)
    arr_uint8 = (arr_clipped * 255.0).astype(np.uint8)
    return Image.fromarray(arr_uint8, mode="RGB")


def saveAsPng(arr_float, output_path, compress_level = 1):
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    img = float_to_uint8_image(arr_float)
    img.save(output_path, format="PNG", compress_level=compress_level)


# ---------------------------
# Noise / Attack Funktionen
# ---------------------------
def add_gaus_noise(img, noise_level = 0.1):
    noise = np.random.normal(loc=0.0, scale=noise_level, size=img.shape).astype(np.float32)
    res = img + noise
    return np.clip(res, 0.0, 1.0)
    #return (img - img.min()) / (img.max() - img.min())


def add_salt_and_pepper_noise(img, amount = 0.02, salt_vs_pepper = 0.5):
    res = img.copy()
    h, w, c = res.shape
    num_pixels = int(np.ceil(amount * h * w))

    # choose pixel indices
    coords = np.column_stack((
        np.random.randint(0, h, size=num_pixels),
        np.random.randint(0, w, size=num_pixels),
    ))

    # set salt or pepper
    for (y, x) in coords:
        if np.random.rand() < salt_vs_pepper:
            res[y, x, :] = 1.0  # white
        else:
            res[y, x, :] = 0.0  # black
    return res


# ---------------------------
# Filtering
# ---------------------------
def lowpass_filter(img, sigma = 2.0):
    # ndimage.gaussian_filter arbeitet kanalweise; wir wenden pro Kanal an.
    out = np.empty_like(img)
    for ch in range(img.shape[2]):
        out[:, :, ch] = ndimage.gaussian_filter(img[:, :, ch], sigma=sigma)
    return np.clip(out, 0.0, 1.0)
def butterworth_lowpass(img, cutoff=100, order=8):
    h, w = img.shape[:2]
    out = np.empty_like(img)
    for ch in range(img.shape[2]):
        f = np.fft.fft2(img[:, :, ch])
        fshift = np.fft.fftshift(f)
        y, x = np.ogrid[:h, :w]
        cy, cx = h // 2, w // 2
        d = np.sqrt((y - cy)**2 + (x - cx)**2)
        mask = 1 / (1 + (d / cutoff)**(2 * order))
        fshift_filtered = fshift * mask
        f_ishift = np.fft.ifftshift(fshift_filtered)
        img_back = np.fft.ifft2(f_ishift)
        out[:, :, ch] = np.real(img_back)
    return np.clip(out, 0.0, 1.0)
def lowpass_window(img, windowSize = 3):
    # ndimage.gaussian_filter arbeitet kanalweise; wir wenden pro Kanal an.
    out = np.empty_like(img)
    for ch in range(img.shape[2]):
        out[:, :, ch] = uniform_filter(img[:, :, ch], size=windowSize)
    return np.clip(out, 0.0, 1.0)


def highpass_filter_clip10_add(img, sigma = 10.0):
    low = lowpass_filter(img, sigma=sigma)
    high = img - low
    # Normalisiere Highpass so dass Werte wieder im sichtbaren Bereich liegen:
    # wir verschieben +0.5 (optional), hier: wir addieren 0.5 damit dunkle/kühle Werte sichtbar bleiben.
    out = high + 0.5
    return np.clip(out, 0.0, 1.0)
def highpass_filter_clip30_add(img, sigma = 30.0):
    low = lowpass_filter(img, sigma=sigma)
    high = img - low
    # Normalisiere Highpass so dass Werte wieder im sichtbaren Bereich liegen:
    # wir verschieben +0.5 (optional), hier: wir addieren 0.5 damit dunkle/kühle Werte sichtbar bleiben.
    out = high + 0.5
    return np.clip(out, 0.0, 1.0)


def median_filter(img, size = 3):
    out = np.empty_like(img)
    for ch in range(img.shape[2]):
        out[:, :, ch] = ndimage.median_filter(img[:, :, ch], size=size)
    return np.clip(out, 0.0, 1.0)


def wiener_filter(img, mysize= (3, 3)):
    out = np.empty_like(img)
    for ch in range(img.shape[2]):
        # wiener gibt float in (ungefähr) gleichem Wertebereich zurück
        out[:, :, ch] = wiener(img[:, :, ch], mysize=mysize)
    return np.clip(out, 0.0, 1.0)


# ---------------------------
# Geometrische Operationen
# ---------------------------
def rotate_image(img, angle: float = 30.0, expand: bool = False, resample=Image.BICUBIC):
    pil = float_to_uint8_image(img)
    rotated = pil.rotate(angle, resample=resample, expand=expand)
    return np.array(rotated).astype(np.float32) / 255.0


def resize(img, scale: float = 2.0, resample=Image.LANCZOS):
    pil = float_to_uint8_image(img)
    w, h = pil.size
    new_size = (max(1, int(round(w * scale))), max(1, int(round(h * scale))))
    resized = pil.resize(new_size, resample=resample)
    return np.array(resized).astype(np.float32) / 255.0


def crop(image, startPoint, endPoint):
    img = np.copy(image)
    x1, y1 = startPoint
    x2, y2 = endPoint
    img[y1:y2, x1:x2, :] = 1.0  # Weiß für RGB
    return img
def crop(image, percent):
    img = np.copy(image)
    h, w = img.shape[:2]
    area = h * w
    rect_area = int(area * percent / 100.0)

    # random rectangle size (w, h)
    rect_h = int(np.sqrt(rect_area))
    rect_w = int(rect_area / rect_h)
    rect_h = min(rect_h, h)
    rect_w = min(rect_w, w)

    # Zufällige Position
    y1 = random.randint(0, h - rect_h)
    x1 = random.randint(0, w - rect_w)
    y2 = y1 + rect_h
    x2 = x1 + rect_w

    img[y1:y2, x1:x2, :] = 1.0  # Weiß für RGB
    return img

def apply_attack(attack, input_path):
    outputPath = "E:\\Workspace Java\\wasser\\src\\jvmMain\\resources2\\imageInterim\\attackedWatermark.png"
    img = load_image_as_float(input_path)
    
    if img is None:
        return f"ERROR|could not read {input_path}"
    
    if ("gaus" in attack):
        res = add_gaus_noise(img, noise_level=0.1)
    elif ("salt" in attack or "pepper" in attack):
        res = add_salt_and_pepper_noise(img)
    #filtering
    elif ("butter-lowpass" in attack):
        res = butterworth_lowpass(img)
    elif ("window-lowpass" in attack):
        res = lowpass_window(img, windowSize=3)
    elif("lowpass85" in attack):
        res = lowpass_filter(img, sigma=0.85)
    elif ("lowpass" in attack):
        res = lowpass_filter(img, sigma=1.0)
        
        
    elif ("highpass_clip10_add" in attack):
        res = highpass_filter_clip10_add(img)
    elif ("highpass_clip30_add" in attack):
        res = highpass_filter_clip30_add(img)
        
        
    elif ("median" in attack):
        res = median_filter(img, (3,1))
    elif ("wiener" in attack):
        res = wiener_filter(img)
    #geometric
    elif ("rotate" in attack):
        res = rotate_image(img, angle=30)
    elif ("enlarge" in attack):
        #Resampling.NEAREST
        res = resize(img, scale=4, resample=Image.NEAREST)
    elif ("shrink" in attack):
        res = resize(img, scale=0.5, resample=Image.NEAREST)
    elif ("crop" in attack):
        #res = crop(img, startPoint=(100, 100), endPoint=(200, 200))
        res = crop(img, percent=20)

    else:
        return f"ERROR|unknown attack {attack}"

    saveAsPng(res, outputPath)
    return outputPath

def main():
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
            attack = parts[0]
            path_b64 = parts[1]
            input_path = base64.b64decode(path_b64).decode('utf-8')
            result = apply_attack(attack, input_path)
            print(result, flush=True)
        except Exception as e:
            print(f"ERROR|{str(e)}", flush=True)

if __name__ == "__main__":
    main()