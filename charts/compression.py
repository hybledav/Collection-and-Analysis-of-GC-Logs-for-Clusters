import argparse
import gzip  
import lzma  
import zstandard as zstd  
import time
import csv
import matplotlib.pyplot as plt  
import numpy as np  
import os  
from abc import ABC, abstractmethod

class Compressor(ABC):
    @abstractmethod
    def compress(self, data):
        pass

class GzipCompressor(Compressor):
    def compress(self, data):
        return gzip.compress(data)  

class LZMACompressor(Compressor):
    def compress(self, data):
        return lzma.compress(data)

class XZCompressor(Compressor):
    def compress(self, data):
        return lzma.compress(data, preset=lzma.FORMAT_XZ)

class ZstdCompressor(Compressor):
    def __init__(self):
        self.compressor = zstd.ZstdCompressor()

    def compress(self, data):
        return self.compressor.compress(data)  

def render_charts(chunk_sizes, results, output_prefix, uncompressed_size):
    algorithms = list(results.keys())
    metrics = ['Compressed Size (bytes)', 'Compression Time (milliseconds)', 'Compression Ratio']  

    for metric in metrics:
        plt.figure(figsize=(12, 6))
        num_chunk_sizes = len(chunk_sizes)
        bar_width = 0.2
        x = np.arange(num_chunk_sizes)
        for i, algorithm in enumerate(algorithms):
            if metric == 'Compression Ratio':
                values = [uncompressed_size / results[algorithm][chunk_size]['Compressed Size (bytes)'] for chunk_size in chunk_sizes]
            else:
                values = [results[algorithm][chunk_size][metric] for chunk_size in chunk_sizes]
            plt.bar(x + i * bar_width, values, width=bar_width, label=algorithm)

        plt.xlabel('Chunk Size (bytes)')
        plt.ylabel(metric)
        plt.title(f'{metric} by Chunk Size')
        plt.xticks(x + bar_width, [str(cs) for cs in chunk_sizes])
        plt.legend()
        plt.grid(axis='y')
        plt.tight_layout()

        chart_filename = f"{output_prefix}_{metric.lower().replace(' ', '_')}.png"
        plt.savefig(chart_filename)
        print(f"Chart saved to {chart_filename}")
        plt.close()

def main():
    parser = argparse.ArgumentParser(description='Compare compression algorithms')
    parser.add_argument('file', help='File to compress')
    parser.add_argument('--chunk_size', type=int, help='Chunk size for compression in bytes')
    parser.add_argument('--chunk_range', nargs=2, type=int, metavar=('MIN', 'MAX'), help='Chunk size range from 2^MIN to 2^MAX')
    parser.add_argument('--throughput', type=int, required=True, help='Total throughput in bytes per second')
    parser.add_argument('--period_diff', type=float, required=True, help='Period difference in seconds for time-based chunking')
    parser.add_argument('--num_multiples', type=int, default=10, help='Number of multiples to consider for period difference')
    parser.add_argument('--output', default='compression_results.csv', help='Output CSV file name (default: compression_results.csv)')
    parser.add_argument('--render_charts', action='store_true', help='Render bar charts for compressed size and compression time')
    args = parser.parse_args()

    if args.chunk_size and args.chunk_range:
        raise ValueError("Cannot specify both chunk_size and chunk_range. Use one or the other.")
    if not args.chunk_size and not args.chunk_range and not (args.throughput and args.period_diff):
        raise ValueError("Must specify either chunk_size or chunk_range.")

    compressors = [
        ("gzip", GzipCompressor()),
        ("zstd", ZstdCompressor()),
        ("xz", XZCompressor()),
        #("lzma", LZMACompressor()),
    ]

    if args.chunk_size:
        chunk_sizes = [args.chunk_size]
    elif args.chunk_range:
        min_exp, max_exp = args.chunk_range
        chunk_sizes = [2 ** i for i in range(min_exp, max_exp + 1)]
    elif args.throughput and args.period_diff:
        chunk_sizes = []
        for i in range(1, args.num_multiples + 1):
            chunk_size = int(args.throughput * args.period_diff * i)
            chunk_sizes.append(chunk_size)

    with open(args.output, mode='w', newline='') as csv_file:
        csv_writer = csv.writer(csv_file)
        
        header = ['Chunk Size (bytes)']
        for name, _ in compressors:
            header.append(f'{name} Compressed Size (bytes)')
            header.append(f'{name} Compression Time (milliseconds) per Chunk')
        csv_writer.writerow(header)

        results = {name: {} for name, _ in compressors}

        for chunk_size in chunk_sizes:
            row = [chunk_size]
            print(f"Chunk size: {chunk_size} bytes")

            for name, compressor in compressors:
                total_compressed_size = 0
                total_compression_time = 0
                compression_times = []  

                with open(args.file, 'rb') as stream:
                    while True:
                        data = stream.read(chunk_size)
                        if not data:
                            break

                        start_time = time.time()
                        compressed_data = compressor.compress(data)  
                        end_time = time.time()

                        chunk_time = (end_time - start_time) * 1000
                        compression_times.append(chunk_time)

                        total_compressed_size += len(compressed_data)
                        total_compression_time += chunk_time

                avg_compression_time = total_compression_time / len(compression_times) if compression_times else 0

                row.append(total_compressed_size)
                row.append(avg_compression_time)

                results[name][chunk_size] = {
                    'Compressed Size (bytes)': total_compressed_size,
                    'Compression Time (milliseconds)': avg_compression_time,
                }

                print(f"  Algorithm: {name}")
                print(f"    Total compressed size: {total_compressed_size} bytes")
                print(f"    Average compression time per chunk: {avg_compression_time:.4f} milliseconds")

            csv_writer.writerow(row)
            print()

    print(f"Results exported to {args.output}")
    uncompressed_size = os.path.getsize(args.file)
    if args.render_charts:
        output_prefix = args.output.replace('.csv', '')
        render_charts(chunk_sizes, results, output_prefix, uncompressed_size)

if __name__ == "__main__":
    main()
