import { ref, computed } from 'vue';
import { getImagePath } from '../http-api';

export interface ImageFilter {
  id: string;
  label: string;
  css: string;
}

export function useImageProcessing() {
  const brightness = ref(0);
  const contrast = ref(0);
  const activeFilterId = ref('original');

  // Restored all your original filters
  const FILTERS: ImageFilter[] = [
    { id: "original", label: "Original", css: "none" },
    { id: "grayscale", label: "Grayscale", css: "grayscale(100%)" },
    { id: "sepia", label: "Sepia", css: "sepia(100%)" },
    { id: "invert", label: "Invert", css: "invert(100%)" },
    { id: "warm", label: "Warm", css: "sepia(40%) saturate(150%) hue-rotate(-10deg)" },
    { id: "cool", label: "Cool", css: "saturate(120%) hue-rotate(30deg) brightness(105%)" },
    { id: "vivid", label: "Vivid", css: "saturate(200%) contrast(110%)" },
    { id: "dramatic", label: "Dramatic", css: "grayscale(30%) contrast(140%) brightness(90%)" },
  ];

  const activeFilterCss = computed(() => {
    const preset = FILTERS.find((f) => f.id === activeFilterId.value)?.css || "none";
    const bVal = 1 + brightness.value / 100;
    const cVal = 1 + contrast.value / 100;
    const adjustments = `brightness(${bVal}) contrast(${cVal})`;
    return preset === "none" ? adjustments : `${preset} ${adjustments}`;
  });

  const resetAdjustments = () => {
    brightness.value = 0;
    contrast.value = 0;
    activeFilterId.value = 'original';
  };

  /**
   * Bakes filters into the image for downloading
   */
  const downloadProcessedImage = async (imageId: number, name: string) => {
    const img = new Image();
    img.crossOrigin = "anonymous";
    img.src = getImagePath(imageId);
    await new Promise((resolve) => (img.onload = resolve));

    const canvas = document.createElement("canvas");
    canvas.width = img.naturalWidth;
    canvas.height = img.naturalHeight;
    const ctx = canvas.getContext("2d")!;
    ctx.filter = activeFilterCss.value;
    ctx.drawImage(img, 0, 0);

    canvas.toBlob((blob) => {
      if (!blob) return;
      const link = document.createElement("a");
      link.href = URL.createObjectURL(blob);
      link.download = `FILTERED_${name}.jpg`;
      link.click();
    }, "image/jpeg", 0.95);
  };

  return { brightness, contrast, activeFilterId, activeFilterCss, FILTERS, resetAdjustments, downloadProcessedImage };
}