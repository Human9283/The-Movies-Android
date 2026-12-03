/*
 * Host-side regression test for the narrow ASF/WMV decoder used by the
 * Android DirectShow source filter.
 *
 * The workflow generates a short WMV2/ASF test clip with FFmpeg, then runs
 * this test against tm_asf_decoder.c. This tests demux/decode and DirectShow
 * RGB24 buffer conversion, not the game's COM graph or Android renderer.
 */
#include "tm_asf_decoder.h"

#include <libavcodec/codec_id.h>
#include <libavutil/avutil.h>

#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

int main(int argc, char **argv) {
    if (argc != 2) {
        fprintf(stderr, "usage: %s input.asf\n", argv[0]);
        return 2;
    }

    tm_asf_decoder *decoder = NULL;
    tm_asf_video_info video;
    char error[256] = {0};
    int rc = tm_asf_decoder_open(argv[1], &decoder, &video, error, sizeof(error));
    if (rc != 0) {
        fprintf(stderr, "decoder open failed: %s\n", error);
        return 1;
    }

    if (video.width != 320 || video.height != 240 ||
        video.codec_id != AV_CODEC_ID_WMV2) {
        fprintf(stderr, "unexpected stream: %dx%d codec=%s (%d)\n",
                video.width, video.height, video.codec_name, video.codec_id);
        tm_asf_decoder_close(decoder);
        return 1;
    }

    const int stride = video.width * 3;
    const size_t capacity = (size_t)stride * (size_t)video.height;
    uint8_t *pixels = malloc(capacity);
    if (!pixels) {
        fprintf(stderr, "could not allocate frame buffer\n");
        tm_asf_decoder_close(decoder);
        return 1;
    }

    int frames = 0;
    int64_t previous_pts = AV_NOPTS_VALUE;
    uint64_t checksum = 0;
    for (;;) {
        tm_asf_frame_info frame;
        rc = tm_asf_decoder_read_rgb24(
            decoder, pixels, capacity, stride, &frame, error, sizeof(error));
        if (rc == TM_ASF_READ_EOF)
            break;
        if (rc != TM_ASF_READ_FRAME) {
            fprintf(stderr, "decoder read failed after %d frames: %s\n",
                    frames, error);
            free(pixels);
            tm_asf_decoder_close(decoder);
            return 1;
        }

        if (frame.pts != AV_NOPTS_VALUE &&
            previous_pts != AV_NOPTS_VALUE && frame.pts <= previous_pts) {
            fprintf(stderr, "non-increasing frame PTS: %lld after %lld\n",
                    (long long)frame.pts, (long long)previous_pts);
            free(pixels);
            tm_asf_decoder_close(decoder);
            return 1;
        }
        if (frame.pts != AV_NOPTS_VALUE)
            previous_pts = frame.pts;

        for (size_t i = 0; i < capacity; ++i)
            checksum += pixels[i];
        ++frames;
        if (frames > 100) {
            fprintf(stderr, "unexpectedly long test stream\n");
            free(pixels);
            tm_asf_decoder_close(decoder);
            return 1;
        }
    }

    /* The generated test pattern has different top and bottom rows. */
    if (frames < 20 || frames > 30 || checksum == 0 ||
        memcmp(pixels, pixels + (size_t)(video.height - 1) * stride,
               (size_t)stride) == 0) {
        fprintf(stderr, "invalid decoded output: frames=%d checksum=%llu\n",
                frames, (unsigned long long)checksum);
        free(pixels);
        tm_asf_decoder_close(decoder);
        return 1;
    }

    printf("ASF/WMV2 decoder PASS: %dx%d, %d frames, bottom-up BGR24, checksum=%llu\n",
           video.width, video.height, frames, (unsigned long long)checksum);
    free(pixels);
    tm_asf_decoder_close(decoder);
    return 0;
}
