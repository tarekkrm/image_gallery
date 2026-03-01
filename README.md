# l1e

A .sh file is provided to automate the database connection, backend compilation, and deployment. However, you need to configure the cremi alias for it to work.

Image Feature Extraction

The system uses normalized histograms as image descriptors to ensure scale invariance.
Normalization Logic

Instead of storing raw pixel counts, each bin is converted into a relative frequency (proportion):
Binnormalized​=TotalPixelsCountbin​​

    Implementation: For any image size, the sum of all histogram bins equals 1.0.

    Purpose: This allows the comparison of images with different resolutions by focusing on the color/intensity distribution rather than absolute pixel numbers.

    Data Type: Descriptors are stored as float arrays for precision and compatibility with distance metrics (e.g., Euclidean distance).