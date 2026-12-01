/* SPDX-License-Identifier: GPL-2.0-or-later */
#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

int encoder_open(const char *, int, int, int, int);
int encoder_width(void), encoder_height(void), encoder_finish(void);
int encoder_start_page(int), encoder_end_page(int), encoder_rows(const unsigned char *, int);
void encoder_close(void);

int main(int argc, char **argv) {
    static const int widths[] = {2892, 2892, 2976, 1356, 2892};
    static const int heights[] = {4125, 4593, 4956, 2076, 3487};
    assert(argc == 2);
    assert(encoder_open(argv[1], -1, 0, 0, 0) != 0);
    for (int paper = 0; paper < 5; paper++) {
        for (int mono = 0; mono <= 1; mono++) {
            char filename[4096];
            assert(snprintf(filename, sizeof(filename), "%s/job-%d-%d.prn", argv[1], paper,
                            mono) < (int)sizeof(filename));
            assert(encoder_open(filename, paper, paper % 4, paper % 4, mono) == 0);
            int width = encoder_width(), height = encoder_height(), band = 24;
            assert(width == widths[paper] && height == heights[paper]);
            unsigned char *rgb = malloc((size_t)width * band * 3);
            assert(rgb);
            for (int remaining = 2; remaining > 0; remaining--) {
                assert(encoder_start_page(remaining) == 0);
                for (int top = 0; top < height; top += band) {
                    int count = height - top < band ? height - top : band;
                    size_t size = (size_t)width * count * 3;
                    memset(rgb, 255, size);
                    if (top == band) {
                        // Exercise both long identical runs and data that cannot be compressed.
                        memset(rgb, remaining * 55, (size_t)width * 3);
                        unsigned value = 17;
                        for (size_t i = (size_t)width * 3; i < size; i++) {
                            value = 1664525u * value + 1013904223u;
                            rgb[i] = (unsigned char)(value >> 24);
                        }
                    }
                    assert(encoder_rows(rgb, count) == 0);
                }
                assert(encoder_end_page(remaining - 1) == 0);
            }
            free(rgb);
            assert(encoder_finish() == 0);
            encoder_close();
        }
    }
}
