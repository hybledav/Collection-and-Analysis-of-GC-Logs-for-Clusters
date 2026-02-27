import re
import pandas as pd
import matplotlib.pyplot as plt
from datetime import datetime, timedelta
import argparse

def parse_gc_log(filename):
    timestamp_pattern = re.compile(r'\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}|\[\d+\.\d+s\]')
    timestamps = []
    sizes = []
    base_time = None

    with open(filename, 'r') as file:
        for line in file:
            match = timestamp_pattern.search(line)
            if match:
                time_str = match.group()
                if 'T' in time_str:
                    parsed_time = datetime.strptime(time_str, "%Y-%m-%dT%H:%M:%S.%f")
                    base_time = parsed_time if base_time is None else base_time
                else:
                    seconds = float(time_str.strip('[]s'))
                    if base_time is None:
                        base_time = datetime.now()
                    parsed_time = base_time + timedelta(seconds=seconds)

                timestamps.append(parsed_time)
                sizes.append(len(line))

    return timestamps, sizes, base_time

def sum_sizes_per_minute(timestamps, sizes, base_time):
    if not timestamps:
        return None, None

    df = pd.DataFrame({'timestamp': timestamps, 'size': sizes})
    df['timestamp'] = df['timestamp'].dt.floor('T')
    size_sums = df.groupby('timestamp')['size'].sum().sort_index()

    first_time = size_sums.index[0]
    relative_minute_times = [(t - first_time).total_seconds() / 60 for t in size_sums.index]

    return size_sums, relative_minute_times

def plot_gc_log_distribution(log_data):
    plt.figure(figsize=(12, 6))

    colors = ['b', 'r', 'g', 'c', 'm', 'y', 'k'] # just in case
    for i, (size_sums, relative_minute_times, label) in enumerate(log_data):
        if size_sums is not None and not size_sums.empty:
            plt.plot(relative_minute_times, size_sums.values / (1024 * 1024), marker='o', linestyle='-', color=colors[i % len(colors)], label=label)

    plt.xlabel('Relative Time (minutes)')
    plt.ylabel('Log Size (MB)')
    plt.title('GC Log Size Distribution Over Time')
    plt.legend()
    plt.grid()
    plt.show()

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description='Parse and visualize GC log sizes.')
    parser.add_argument('log_files', nargs='+', type=str, help='Paths to the GC log files')
    parser.add_argument('--labels', nargs='+', type=str, help='Labels for the log files', default=None)
    args = parser.parse_args()

    if args.labels is None:
        args.labels = [f'Log {i+1}' for i in range(len(args.log_files))]
    elif len(args.labels) < len(args.log_files):
        args.labels.extend([f'Log {i+1}' for i in range(len(args.labels), len(args.log_files))])

    log_data = []
    for log_file, label in zip(args.log_files, args.labels):
        timestamps, sizes, base_time = parse_gc_log(log_file)
        size_sums, relative_minute_times = sum_sizes_per_minute(timestamps, sizes, base_time)
        log_data.append((size_sums, relative_minute_times, label))

    plot_gc_log_distribution(log_data)