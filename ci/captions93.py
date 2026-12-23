"""Diagnostic caption word error test. No device or user recordings."""
import ctypes as ct
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
from zipfile import ZipFile

import espeakng_loader as loader
import vosk

voices={
    "en-us-0.15":("en-us","please call me again tomorrow morning we will meet at the office at ten"),
    "en-in-0.4":("en-us","please call me again tomorrow morning we will meet at the office at ten"),
    "fr-0.22":("fr","bonjour je vous appelle demain matin nous avons une réunion au bureau à dix heures"),
    "es-0.42":("es","buenos días te llamo mañana por la mañana tenemos una reunión en la oficina a las diez")
}
def distance(a,b):
    prev=list(range(len(b)+1))
    for i,x in enumerate(a):
        row=[i+1]
        for j,y in enumerate(b):
            row.append(min(row[j]+1,prev[j+1]+1,prev[j]+(x!=y)))
        prev=row
    return prev[-1]

lib=ct.CDLL(loader.get_library_path())
rate=lib.espeak_Initialize(2,0,os.fsencode(loader.get_data_path()),0)
assert rate>0
audio=bytearray()
@ct.CFUNCTYPE(ct.c_int,ct.c_void_p,ct.c_int,ct.c_void_p)
def collect(pointer,n,events):
    if pointer and n: audio.extend(ct.string_at(pointer,n*2))
    return 0
lib.espeak_SetSynthCallback(collect)

def sample(voice,text):
    audio.clear()
    assert lib.espeak_SetVoiceByName(voice.encode())==0,voice
    data=text.encode()+b'\x00'
    assert lib.espeak_Synth(data,ct.c_size_t(len(data)),0,1,0,1|4096,None,None)==0
    assert lib.espeak_Synchronize()==0 and len(audio)>rate
    return subprocess.check_output(['ffmpeg','-v','error','-f','s16le','-ar',str(rate),'-ac','1',
        '-i','pipe:0','-ar','16000','-f','s16le','pipe:1'],input=bytes(audio))

def run(directory):
    vosk.SetLogLevel(-1)
    source=Path('app/src/main/java/com/sentongoharuna/pulse/DuSpeech75.kt').read_text()
    for model,(voice,line) in voices.items():
        archive=directory/('model-'+model+'.zip')
        digest=hashlib.sha256(archive.read_bytes()).hexdigest()
        assert re.search('"'+re.escape(model)+'","[a-z]+","'+digest+'"',source)
        with tempfile.TemporaryDirectory() as folder:
            with ZipFile(archive) as z:z.extractall(folder)
            rec=vosk.KaldiRecognizer(vosk.Model(str(Path(folder)/('vosk-model-small-'+model))),16000)
            pcm=sample(voice,line)
            words=[]
            for i in range(0,len(pcm),3200):
                if rec.AcceptWaveform(pcm[i:i+3200]):words.extend(json.loads(rec.Result())['text'].split())
            words.extend(json.loads(rec.FinalResult())['text'].split())
            total=len(line.split())
            errors=distance(line.split(),words)
            print(f'{model} | {errors} / {total} | {errors/total:.1%} | {" ".join(words)}',flush=True)
            del rec
if __name__=='__main__':
    run(Path(sys.argv[1]))
