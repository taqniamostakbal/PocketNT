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
| English | [6.44 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/a59019b7-e04b-4a43-8182-4b30dbd9e1f2/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_en-us.esd) | `72a1aa95966f4b077f97a048dcdbdc09166a9bb0b8a43effd384f3976783c77a` |
| Chinese (Simplified) | [6.66 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/46ffa33a-ee7f-4ca7-83c8-1505e8816c76/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_zh-cn.esd) | `b67c917daca0104ec1c01e35048f569026539d7f4ed082997d9200b7b055a795` |
| Arabic | [6.40 GB](http://dl.delivery.mp.microsoft.com/filestreamingservice/files/de43fd8e-d02d-4b22-be2e-6fa35c8bc643/26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_ar-sa.esd) | `718d317583ab6503a5bb588c8a299886cc4dc0e3358687e8f08dc6d822d994b6` |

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
them. For the app to offer one, it takes a line in `WindowsImage.java` and a pass of all tests.

The app itself follows the phone's language, or the one chosen in it: English, Simplified Chinese, Spanish or Arabic. Its texts are in `app/res/values/strings.xml`; a
translation is a copy of that file and a line in `app/res/xml/locales_config.xml`.

## Other images, for development

`pntsetup` and `scripts/make_rootfs.py` are less strict than the app. `pntsetup` reads `.iso`, `.wim` and `.esd` files with any edition for
ARM64, which is how a newer Windows is tried out:

```bash
adb shell "cd /data/local/tmp/pnt && ./pntsetup list image.esd && ./pntsetup install image.esd 6 rootfs --edge"
```

6 is the number of the edition in the list. The shell, the graphics driver and the audio library then go into
`rootfs/Windows/System32`.
