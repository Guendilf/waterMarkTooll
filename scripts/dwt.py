import pywt
import numpy as np
import sys
import json

def dwt(img, variant='haar'):
    img_np = np.array(img)
    ll,(lh,hl,hh) = pywt.dwt2(img_np, variant)
    return [ll.tolist(), lh.tolist(), hl.tolist(), hh.tolist()]

def idwt(data, variant='haar'):
    ll, lh, hl, hh = map(np.array, data)
    img = pywt.idwt2((ll, (lh, hl, hh)), variant)
    return img.tolist()

if __name__ == '__main__':
    if len(sys.argv) < 2:
        print("Usage: dwt.py <methode> <img_path as json> <variant?>")
        exit(1)
    method = sys.argv[1]
    img_path = sys.argv[2]
    variant = sys.argv[3] if len(sys.argv) > 3 else 'haar'

    with open(img_path, 'r') as f:
        img_data = json.load(f)

    if method == "dwt":
        result = dwt(img_data, variant)
    elif method == "idwt":
        result = idwt(img_data, variant)
    else:
        sys.exit(1)

    print(json.dumps(result))
