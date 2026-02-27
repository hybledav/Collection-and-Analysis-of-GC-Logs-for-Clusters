import time
import re
import sys
import os

def parse_gc_log(input_file, output_file, line_count):
    with open(input_file, 'r') as infile, open(output_file, 'w') as outfile:
        previous_timestamp = 0

        for line in infile:
            if line_count == 0:
                break
            line_count -= 1
            g1_match = re.search(r'\[(\d+\.\d+)\w\]', line) # G1 pre/post JDK 9
            c4_match = re.match(r'^(\[\s*([^]]+?)\s*\])?\[(\d+\.\d+)', line) # C4

            current_timestamp = None
            if g1_match:
                current_timestamp = float(g1_match.group(1))
            elif c4_match:
                current_timestamp = float(c4_match.group(3))
            
            if current_timestamp is not None:
                sleep_time = current_timestamp - previous_timestamp
                if sleep_time > 0:
                    time.sleep(sleep_time)

                print(line.strip())
                outfile.write(line)
                outfile.flush()
                previous_timestamp = current_timestamp

if __name__ == "__main__":
    input_file = os.getenv("INPUT_FILE")
    output_file = os.getenv("OUTPUT_FILE")
    line_count = os.getenv("LINES", "-1")
    try:
        line_count = int(line_count)
    except ValueError:
        line_count = -1
    print(f"Input file: {input_file}")
    print(f"Output file: {output_file}")
    print(f"Line count: {line_count}")
    if not input_file or not output_file:
        raise ValueError("Both INPUT_FILE and OUTPUT_FILE environment variables must be set.")

    parse_gc_log(input_file, output_file, line_count)

    print("BEGINNING GC LOG")

    with open(output_file, 'r') as outfile:
        sys.stdout.write(outfile.read())
