# The Windows image

PocketNT brings its own kernel, but the programs and DLLs of Windows itself are Microsoft's, and are not part of
the app or of this repository. The app gets them from Microsoft, as an image of Windows 11 for ARM64. Microsoft's
license terms apply to it.

## One version, one kind of file

PocketNT is made for **Windows 11 Pro 26H2, build 26300.10251**, the version Microsoft offers now, and tested as a whole with it.
Other versions are not supported.

PocketNT 0.1.0 to 0.1.2 installed 24H2. A Windows that is installed stays what it is when PocketNT is updated, but nothing is
tested with 24H2 any more. To move to 26H2, use *Install Windows again*. Your files stay, installed
programs and settings do not.

They come as `.esd` files ("electronic software download"), compressed archives of an installed Windows. Microsoft's own Media
Creation Tool downloads the same files when it makes installation media.

| Language | File | SHA-256 |
| --- | --- | --- |
| English (United States) | [6.44 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/a59019b7-e04b-4a43-8182-4b30dbd9e1f2/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_en-us.esd) | `72a1aa95966f4b077f97a048dcdbdc09166a9bb0b8a43effd384f3976783c77a` |
| Chinese (Simplified) | [6.66 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/46ffa33a-ee7f-4ca7-83c8-1505e8816c76/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_zh-cn.esd) | `b67c917daca0104ec1c01e35048f569026539d7f4ed082997d9200b7b055a795` |
| Czech | [6.34 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/d92b1ee1-4bbe-4281-b9b6-004e64028c81/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_cs-cz.esd) | `e974ab13e42a1ede215644d3866fb3496e52dc906269337e0bc3b2af6393d08e` |
| German | [6.47 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/a5341bd8-e05a-461c-931a-7191a97b8cff/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_de-de.esd) | `f3edbd771e9999ba9ad546b6f67d8064c3f1275866fad9bdcbcd770a0b09d082` |
| Spanish (Spain) | [6.47 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/c28d1a93-6df8-48e5-b904-a8d0d7d6aa4f/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_es-es.esd) | `ac16534403a3ffd83823090d0eed03b4f7db6ee8ea6d0fe9c90bb344603a97ac` |
| French | [6.49 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/5957d0b6-ace4-4fb7-91d8-030be41ec3dc/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_fr-fr.esd) | `a5df3a17177b51e7448dd14daa98b5a2e471bd10355f49e9c50106ebb4e72323` |
| Italian | [6.37 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/b493fa05-4ff4-48d3-8b3c-c64d9caabaf0/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_it-it.esd) | `5ec780825ed3d7b1380c446d849beb4ace7f30486cdb645ff1c678322e99c582` |
| Dutch | [6.34 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/221af3d8-60f4-4b57-ab72-0d2ac96f2302/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_nl-nl.esd) | `cfc6595e4ca10a4e924056151dc30236b07361fc2a5505eb24ec4515656740b8` |
| Polish | [6.37 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/1cfacdf1-461a-46dc-85e5-3525163417a0/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_pl-pl.esd) | `65fbe204df1e8ae1a985dc5d989757803cbfbac5c073ada3e1bf1a1a7d8c23c4` |
| Portuguese (Brazil) | [6.42 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/a88db6c5-2f70-4f5e-8d0f-ac2d045622e4/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_pt-br.esd) | `703d180e7926c5f8925437f409908ed5168343c4369187a2a384d568e7796f4b` |
| Romanian | [6.29 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/bad3e093-79e6-4e07-bb73-f28bc27b1e5f/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_ro-ro.esd) | `33364f7b034f7ea403fd6fd42314ff755196d8c352dfa008063e2d08ce4857be` |
| Turkish | [6.35 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/79dc69d6-8580-4965-b023-f091077d6696/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_tr-tr.esd) | `a89b36e5f53dbf3a81fa53f565be3b677870065ec876894d2a651bdb7cfe4896` |
| Russian | [6.40 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/be2c279f-ab4e-424e-8e25-4267630d575b/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_ru-ru.esd) | `d9d61be7bc21bfd3150a61bbbaf0207acd4320783191d7ae966bb611f0c8cee4` |
| Ukrainian | [6.34 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/9d89dfaf-70d5-461e-b036-18877d0acb77/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_uk-ua.esd) | `eaa6eeb71b622603cbf01f8aa12fe6e94c74a848b26137a08ce9ca955300adb3` |
| Thai | [6.35 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/2a1acf89-fc64-4fcf-a79d-6752d9fc0dd5/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_th-th.esd) | `f66209077f76c5a3bc8bffffb0e2a4bf5f677ef52e0ff93580c6ebbe1fd63bd0` |
| Arabic | [6.40 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/de43fd8e-d02d-4b22-be2e-6fa35c8bc643/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_ar-sa.esd) | `718d317583ab6503a5bb588c8a299886cc4dc0e3358687e8f08dc6d822d994b6` |
| Japanese | [6.56 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/bafa0a96-ff13-47cd-bc61-bae4222b259c/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_ja-jp.esd) | `03da463568f6b75b148de76ea78956222dcb8ad4bffd6c3e7d9118537a699f95` |
| Korean | [6.38 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/9c068c8a-3956-42f8-a3cd-fdcab3b80e42/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_ko-kr.esd) | `23a47a31e87698c77409a1d4f1fa5d564be7099dc898ad6e6e3cd630301ae62c` |
| Chinese (Traditional) | [6.56 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/b5ffe614-0f60-46e5-9374-e6ebfe4873c2/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_zh-tw.esd) | `982b22a43059c6800b8026e8b1ca1942b3a97663843d2fab0ee23151b690e757` |

The app takes these files only, and checks every byte before it installs: the server's connection is not encrypted.
ISO files are not supported.

Should Microsoft take the files away one day, the app still takes them from somebody who kept them. A check once a week tells the project when that happens.

### Where the addresses come from

Microsoft's catalogue lists the files with their addresses and sums. The Media Creation Tool asks a server for it:

```
POST https://fe3.delivery.mp.microsoft.com/UpdateMetadataService/updates/search/v1/bydeviceinfo/
{"Products":"PN=Windows.Products.Cab.amd64&V=0.0.0.0","DeviceAttributes":"DUScan=1;OSVersion=10.0.26100.1"}
```

The answer has the address of `products.cab`; in it, `products.xml` has the files for ARM64 too. The server's certificate comes from
Microsoft's own root of 2011, which computers without Windows may have to be given.

## Where it is kept

The app downloads into the phone's `Download/PocketNT` folder and leaves the file there, for the next time Windows is
installed. You can delete it, on the last page of the setup or in any file manager, and copy it to other devices. It stays when the
app is removed; the app that is installed later has to be shown the file with *Choose file*, since Android hides it.

A computer can download the file too. To get it onto the phone, use something that takes files over 4 GB, such as a
USB cable.

## Space

6.4 GB for the image and 5 GB for what the app takes from it, Microsoft Edge included. As programs are used, the app adds
up to a few hundred megabytes of prepared copies of their DLLs, and 220 MB of .NET's libraries compiled for the processor.

## Languages

Windows has the language of its image. To change it, install Windows again. An English Windows shows, opens and
types Chinese, Japanese and Korean text just as well; only its own menus and dialogs are English, and old programs that do not
know Unicode need the Windows of their language.

Microsoft has each version in 38 languages, one file each. PocketNT's kernel has the code pages and fonts for all of
them. For the app to offer one, it takes a line in `WindowsImage.java` and at least the short check of `scripts/test_language.sh`.

The app itself follows the phone's language, or the one chosen in it, of 25. Its texts are in `app/res/values/strings.xml`; a
translation is a copy of that file and a line in `app/res/xml/locales_config.xml`.

## Other images, for development

`pntsetup` and `scripts/make_rootfs.py` are less strict than the app. `pntsetup` reads `.iso`, `.wim` and `.esd` files with any edition for
ARM64, which is how a newer Windows is tried out:

```bash
adb shell "cd /data/local/tmp/pnt && ./pntsetup list image.esd && ./pntsetup install image.esd 6 rootfs --edge"
```

6 is the number of the edition in the list. The shell, the graphics driver and the audio library then go into
`rootfs/Windows/System32`.
