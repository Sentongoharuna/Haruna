"""Write the DU Lab v1 to HLG 1D desktop LUT to standard output."""
import math

def inverse(x):
    white = (math.exp((.75 - .55991073) / .17883277) + .28466892) / 12
    linear = math.expm1(x * math.log(1025)) * white / 64
    if linear <= 1 / 12:
        return math.sqrt(3 * linear)
    return min(1., .17883277 * math.log(12 * linear - .28466892) + .55991073)

if __name__ == "__main__":
    print('# Experimental DU Lab v1 to BT.2020 HLG. Full RGB signals only.')
    print('TITLE "DU Lab v1 to HLG high precision"')
    print('LUT_1D_SIZE 65536')
    print('DOMAIN_MIN 0 0 0')
    print('DOMAIN_MAX 1 1 1')
    for i in range(65536):
        code = f"{inverse(i / 65535):.10f}"
        print(code, code, code)
