import { ref, computed } from "vue";
import { getImagePath } from "../http-api";

export interface ImageFilter {
  id: string;
  label: string;
  css: string;
}

export function useImageProcessing() {
  const brightness = ref(0); // Range: -100 to 100
  const contrast = ref(0); // Range: -100 to 100
  const activeFilterId = ref("original");

  // List of all preset filters available in the UI
  const FILTERS: ImageFilter[] = [
    { id: "original", label: "Original", css: "none" },
    { id: "grayscale", label: "Grayscale", css: "grayscale(100%)" },
    { id: "sepia", label: "Sepia", css: "sepia(100%)" },
    { id: "invert", label: "Invert", css: "invert(100%)" },
    {
      id: "warm",
      label: "Warm",
      css: "sepia(40%) saturate(150%) hue-rotate(-10deg)",
    },
    {
      id: "cool",
      label: "Cool",
      css: "saturate(120%) hue-rotate(30deg) brightness(105%)",
    },
    { id: "vivid", label: "Vivid", css: "saturate(200%) contrast(110%)" },
    {
      id: "dramatic",
      label: "Dramatic",
      css: "grayscale(30%) contrast(140%) brightness(90%)",
    },
  ];

  /**
   * Merges the preset CSS with manual brightness and contrast sliders.
   * CSS brightness(1) is normal. We map -100/100 to 0/2.
   */
  const activeFilterCss = computed(() => {
    const preset =
      FILTERS.find((f) => f.id === activeFilterId.value)?.css || "none";
    const bVal = 1 + brightness.value / 100;
    const cVal = 1 + contrast.value / 100;
    const adjustments = `brightness(${bVal}) contrast(${cVal})`;

    return preset === "none" ? adjustments : `${preset} ${adjustments}`;
  });

  const resetAdjustments = () => {
    brightness.value = 0;
    contrast.value = 0;
    activeFilterId.value = "original";
  };

  /**
   * Applies the current filters to a Canvas to allow downloading the result.
   */
  const downloadProcessedImage = async (imageId: number, name: string) => {
    const img = new Image();
    img.crossOrigin = "anonymous"; // Needed for Canvas security
    img.src = getImagePath(imageId);

    await new Promise((resolve) => (img.onload = resolve));

    const canvas = document.createElement("canvas");
    canvas.width = img.naturalWidth;
    canvas.height = img.naturalHeight;
    const ctx = canvas.getContext("2d")!;

    ctx.filter = activeFilterCss.value; // Bake CSS filters into Canvas context
    ctx.drawImage(img, 0, 0);

    canvas.toBlob(
      (blob) => {
        if (!blob) return;
        const link = document.createElement("a");
        link.href = URL.createObjectURL(blob);
        link.download = `EDITED_${name}.jpg`;
        link.click();
      },
      "image/jpeg",
      0.95,
    );
  };

  return {
    brightness,
    contrast,
    activeFilterId,
    activeFilterCss,
    FILTERS,
    resetAdjustments,
    downloadProcessedImage,
  };
}
