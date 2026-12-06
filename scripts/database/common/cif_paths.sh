#!/usr/bin/env bash

: "${DT_CIF_ROOT:?DT_CIF_ROOT is not set}"
: "${DT_CIF_PROPERTIES:?DT_CIF_PROPERTIES is not set}"

INPUT_FOLDER="$(get_property dt.cifreader.ciffile.input.path)"
OUTPUT_FOLDER="$(get_property dt.cifreader.ciffile.output.path)"
FULL_FOLDER="$(get_property dt.cifreader.ciffile.full.path)"
UPDATE_FOLDER="$(get_property dt.cifreader.ciffile.update.path)"

CIF_FULL_INPUT="${DT_CIF_ROOT%/}/${INPUT_FOLDER%/}/${FULL_FOLDER%/}"
CIF_FULL_OUTPUT="${DT_CIF_ROOT%/}/${OUTPUT_FOLDER%/}/${FULL_FOLDER%/}"

CIF_UPDATE_INPUT="${DT_CIF_ROOT%/}/${INPUT_FOLDER%/}/${UPDATE_FOLDER%/}"
CIF_UPDATE_OUTPUT="${DT_CIF_ROOT%/}/${OUTPUT_FOLDER%/}/${UPDATE_FOLDER%/}"
