/* SPDX-License-Identifier: GPL-2.0-or-later */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "epson-escpr-pvt.h"
#include "epson-escpr-api.h"
#include "epson-escpr-media.h"
#include "epson-escpr-services.h"
#include "epson-escpr-mem.h"
#include "epson-protocol.h"
#include "linux_cmn.h"

extern EPS_ERR_CODE SetupJobAttrib(const EPS_JOB_ATTRIB *);
extern EPS_ERR_CODE SendStartJob(EPS_BOOL);
extern EPS_ERR_CODE PrintBand(const EPS_UINT8 *, EPS_UINT32, EPS_UINT32 *);
extern EPS_PRINT_JOB printJob;
extern EPS_CMN_FUNC epsCmnFnc;
extern EPS_INT32 libStatus;
extern EPS_UINT32 sendDataBufSize, tmpLineBufSize;
extern EPS_UINT8 *sendDataBuf, *tmpLineBuf;
extern EPS_JOB_FUNCS jobFnc;

static FILE *spool;
static int write_failed;
static EPS_PRINTER_INN printer;

EPS_ERR_CODE write_spool(const EPS_UINT8 *data, EPS_UINT32 size, EPS_UINT32 *sent) {
    *sent = (EPS_UINT32)fwrite(data, 1, size, spool);
    if (*sent != size) write_failed = 1;
    return write_failed ? EPS_ERR_OPR_FAIL : EPS_ERR_NONE;
}

static EPS_ERR_CODE end_transport(void) {
    return EPS_ERR_NONE;
}

void encoder_close(void) {
    if (spool) fclose(spool);
    spool = NULL;
    free(sendDataBuf);
    free(tmpLineBuf);
    sendDataBuf = tmpLineBuf = NULL;
    sendDataBufSize = tmpLineBufSize = 0;
    memset(&printJob, 0, sizeof(printJob));
}

int encoder_open(const char *path, int paper, int media, int quality, int mono) {
    static const int paper_id[] = {EPS_MSID_A4, EPS_MSID_USER, EPS_MSID_LEGAL,
                                    EPS_MSID_4X6, EPS_MSID_USER};
    static const int media_id[] = {EPS_MTID_PLAIN, EPS_MTID_PLAIN,
                                    EPS_MTID_GLOSSYPHOTO, EPS_MTID_MATTE};
    static const int quality_id[] = {EPS_MQID_NORMAL, EPS_MQID_DRAFT,
                                      EPS_MQID_NORMAL, EPS_MQID_HIGH};
    if (spool || paper < 0 || paper >= 5 || media < 0 || media >= 4 ||
        quality < 0 || quality >= 4) return -1;
    spool = fopen(path, "wb");
    if (!spool) return -1;
    write_failed = 0;
    epsCmnFnc = (EPS_CMN_FUNC){
        .version = EPS_CMNFUNC_VER_CUR, .memAlloc = epsmpMemAlloc,
        .memFree = epsmpMemFree, .sleep = epsmpSleep, .getTime = epsmpGetTime,
        .getLocalTime = epsmpGetLocalTime, .lockSync = epsmpLockSync,
        .unlockSync = epsmpUnlockSync
    };
    memset(&printer, 0, sizeof(printer));
    memset(&jobFnc, 0, sizeof(jobFnc));
    printer.language = EPS_LANG_ESCPR;
    printer.protocol = EPS_PROTOCOL_LPR; /* Epson's raw filter uses unidirectional framing. */
    printJob.printer = &printer;
    printJob.bComm = TRUE;
    printJob.platform = 0x04;
    libStatus = EPS_STATUS_INITIALIZED;
    jobFnc.EndJob = end_transport;
    obsClear();
    memInspectEndian();
    EPS_JOB_ATTRIB attr = {
        .version = EPS_JOB_ATTRIB_VER_4,
        .mediaSizeIdx = paper_id[paper], .mediaTypeIdx = media_id[media],
        .printQuality = quality_id[quality], .colorPlane = EPS_CP_FULLCOLOR,
        .colorMode = mono ? EPS_CM_MONOCHROME : EPS_CM_COLOR,
        .printLayout = EPS_MLID_BORDERS, .inputResolution = EPS_IR_360X360,
        .duplex = EPS_DUPLEX_NONE, .copies = 1, .paperSource = EPS_MPID_REAR,
        .feedDirection = EPS_FEEDDIR_PORTRAIT, .apfAutoCorrect = EPS_APF_ACT_STANDARD,
        .userDefWidth = 210.0 * 360 / 25.4,
        .userDefHeight = (paper == 1 ? 330.0 : 252.0) * 360 / 25.4
    };
    int error = SetupJobAttrib(&attr);
    if (!error) {
        sendDataBufSize = printJob.printableAreaWidth * 3 + 256;
        tmpLineBufSize = sendDataBufSize;
        sendDataBuf = malloc(sendDataBufSize);
        tmpLineBuf = malloc(tmpLineBufSize);
        error = sendDataBuf && tmpLineBuf ? SendStartJob(FALSE) : -1;
    }
    if (!error && write_failed) error = -1;
    if (error) encoder_close();
    else printJob.jobStatus = EPS_STATUS_ESTABLISHED;
    return error;
}

int encoder_width(void) { return printJob.printableAreaWidth; }
int encoder_height(void) { return printJob.printableAreaHeight; }
int encoder_start_page(int remaining) { return epsStartPage(NULL, remaining); }
int encoder_rows(const unsigned char *rgb, int count) {
    EPS_UINT32 lines = count;
    int error = PrintBand(rgb, encoder_width(), &lines);
    return error ? error : lines == (EPS_UINT32)count ? 0 : -1;
}
int encoder_end_page(int remaining) { return epsEndPage(remaining); }

int encoder_finish(void) {
    int result = epsEndJob();
    if (fflush(spool) || write_failed) result = -1;
    encoder_close();
    return result;
}
