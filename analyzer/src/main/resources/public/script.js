const defaultAccumulatorOption = document.createElement('option');
defaultAccumulatorOption.value = "default";
defaultAccumulatorOption.textContent = "Select existing accumulator";

// shared state
let slider;
let timeline;
let startTime;
let log;
let loading = false;

// helpers
function getSliderValues() {
    if (timeline.length === 1) {
        return [0, 0];
    }
    return slider.noUiSlider.get();
}

function showToast(message, type = "info", duration = 3000) {
    const backgroundColors = {
        info: "linear-gradient(90deg, #2193b0, #6dd5ed)",
        success: "linear-gradient(90deg, #56ab2f, #a8e063)",
        error: "linear-gradient(90deg, #ff4e50, #f9d423)",
    };

    const icons = {
        info: "ℹ️",
        success: "✔️",
        error: "❌",
    };

    return Toastify({
        text: `<div style="display: flex; align-items: center; gap: 10px;">
                    <span style="font-size: 1.5rem;">${icons[type]}</span>
                    <span>${message}</span>
                </div>`,
        duration: duration,
        gravity: "top",
        position: "right",
        escapeMarkup: false,
        style: {
            background: backgroundColors[type] || backgroundColors.info,
            color: "white",
            borderRadius: "10px",
            padding: "10px 15px",
            boxShadow: "0 4px 6px rgba(0, 0, 0, 0.1)",
            fontSize: "1rem",
            fontFamily: "Arial, sans-serif",
        },
    }).showToast();
}

function makeRequest(url, waitingMessage, successMessage, errorMessage) {
    if (loading) return Promise.reject("Another request is in progress");
    loading = true;
    document.getElementById('logSelector').disabled = true;
    document.getElementById("accumulators").disabled = true;
    slider?.setAttribute('disabled', true);
    let toast = showToast(waitingMessage, "info", 20_000);
    document.body.style.cursor='wait';
    return new Promise((resolve, reject) => {
        fetch(url)
            .then(response => {
                if (!response.ok) {
                    return response.json().then(errorData => {
                        const errorMessage = errorData.error || 'Unknown error';
                        throw new Error(errorMessage);
                    });
                }
                return response.json();
            })
            .then(data => {
                showToast(successMessage, "success");
                resolve(data);
            })
            .catch(error => {
                showToast(errorMessage + ": " + error.message, "error");
                reject(error);
            })
            .finally(() => {
                loading = false;
                slider?.removeAttribute('disabled');
                document.getElementById('logSelector').disabled = false;
                document.getElementById("accumulators").disabled = false;
                document.body.style.cursor='default';
                toast.hideToast();
            });
    });
}

function getTimelineValue() {
    const values = getSliderValues();
    const from = timeline[Math.floor(values[0])];
    const to = timeline[Math.floor(values[1])];
    return [from, to];
}

//initial call
makeRequest('/getLogs', "Fetching logs, please wait...", "Logs loaded successfully!", "Error loading logs")
    .then(data => {
        const logSelector = document.getElementById('logSelector');

        const sortedPaths = data.sort((b, a) => {
            const lastPartA = a.split('/').pop();
            const lastPartB = b.split('/').pop();
            return lastPartA.localeCompare(lastPartB);
        });

        sortedPaths.forEach(path => {
            const option = document.createElement('option');
            option.value = path;
            option.textContent = path + " - " + new Date(path.split('/').pop() * 1000).toLocaleString();
            logSelector.appendChild(option);
        });
    });

// buttons
document.getElementById('gclaAppButton').addEventListener('click', function () {
    const [from, to] = getTimelineValue();
    makeRequest(`/opengcla?prefix=${log}&from=${from}&to=${to}`,
        "Opening GCLA, please wait...", "GCLA opened successfully!", "Error opening GCLA")
        .then(data => {
            const newWindow = window.open('', '_blank');
            newWindow.document.write(data.html);
            newWindow.document.close();
        });
});

document.getElementById('gclaExportButton').addEventListener('click', function () {
    const [from, to] = getTimelineValue();
    makeRequest(`/gclaExport?prefix=${log}&from=${from}&to=${to}`,
        "Generating GCLA, please wait...", "GCLA generated successfully!", "Error generating GCLA")
        .then(data => {
            window.open(data.url, '_blank');
        });
});

document.getElementById('downloadButton').addEventListener('click', function () {
    const [from, to] = getTimelineValue();
    makeRequest(`/getUrl?prefix=${log}&from=${from}&to=${to}`,
        "Downloading logs, please wait...", "Logs downloaded successfully!", "Error downloading logs")
        .then(data => {
            window.location.href = data.url;
        })
});

document.getElementById('copyUrlButton').addEventListener('click', function () {
    const [from, to] = getTimelineValue();
    makeRequest(`/getUrl?prefix=${log}&from=${from}&to=${to}`,
        "Copying URL to clipboard, please wait...", "URL copied successfully!", "Error copying URL")
        .then(data => {
            navigator.clipboard.writeText(data.url);
        })
});

document.getElementById('gceasyButton').addEventListener('click', function () {
    const [from, to] = getTimelineValue();
    makeRequest(`/gc-easy?prefix=${log}&from=${from}&to=${to}&compression=${compressionInput.value}`,
        "Sending to GC-EASY, please wait...", "Sent to GC-EASY successfully!", "Error sending to GC-EASY")
        .then(data => {
            window.open(data.url, '_blank');
        });
});

document.getElementById('jifaButton').addEventListener('click', function () {
    const [from, to] = getTimelineValue();
    makeRequest(`/jifa?prefix=${log}&from=${from}&to=${to}`,
        "Sending to Jifa, please wait...", "Sent to Jifa successfully!", "Error sending to Jifa")
        .then(data => {
            window.open(data.url, '_blank');
        })
});

document.getElementById('logSelector').addEventListener('change', function (){
    log = this.value;
    if (log) {
        makeRequest(`/timeline?prefix=${encodeURIComponent(log)}`, "Fetching timeline, please wait...", "Timeline loaded successfully!", "Error loading timeline")
            .then(data => {
                console.log(data)
                timeline = data.timeline;
                let accumulators = data.accumulators;
                startTime = data.startTime;
                if (startTime !== undefined) {
                    timeline.unshift(startTime);
                } else {
                    timeline.unshift(0);
                    showToast("No start time found in the timeline!", "error");
                }

                const decompressionText = " (decompressing needed)";

                function removeComp(element) {
                    element.innerText = element.innerText.replace(decompressionText, "");
                }

                function appendComp(element) {
                    if (!element.innerText.includes(decompressionText)) {
                        element.innerText += decompressionText;
                    }
                }

                compressionInput = document.getElementById('compression');
                compressionInput.value = data.compression;
                if (compressionInput.value === "null") {
                    compressionInput.value = "Unknown compression";
                } else if (compressionInput.value === "none") {
                    removeComp(document.getElementById('jifaButton'));
                    removeComp(document.getElementById('gclaAppButton'));
                    removeComp(document.getElementById('gclaExportButton'));
                } else {
                    appendComp(document.getElementById('gclaExportButton'));
                    appendComp(document.getElementById('gclaAppButton'));
                    appendComp(document.getElementById('jifaButton'));
                }

                const accs = document.getElementById("accumulators");
                while (accs.firstChild) {
                    accs.removeChild(accs.firstChild);
                }
                accs.appendChild(defaultAccumulatorOption);

                for(let accumulator of accumulators) {
                    const option = document.createElement('option');
                    accumulator = accumulator.split("/").pop();
                    option.value = accumulator;
                    const match = accumulator.match(/accumulator-(\d+)-(\d+)/);
                    if (match) {
                        const [_, accFrom, accTo] = match;
                        const fromIndex = timeline.indexOf(Number(accFrom)) - 1;
                        const toIndex = timeline.indexOf(Number(accTo));
                        const fromDate = new Date(Number(accFrom) * 1).toLocaleString();
                        const toDate = new Date(Number(accTo) * 1).toLocaleString();
                        if (fromIndex == 0 && toIndex == timeline.length - 1) {
                            option.textContent = `${accumulator} (full log)`;
                        } else {
                            option.textContent = `${accumulator} (${fromDate} - ${toDate})`;
                        }
                    } else {
                        option.textContent = `${accumulator}`;
                    }

                    accs.appendChild(option);
                }

                slider = document.getElementById('slider');
                if (slider.noUiSlider) slider.noUiSlider.destroy();

                if (timeline.length !== 1) {
                    noUiSlider.create(slider, {
                        start: [0, timeline.length - 1],
                        connect: true,
                        margin: 1,
                        range: {
                            min: 0,
                            max: timeline.length - 1
                        },
                        step: 1
                    });

                    slider.noUiSlider.on('change', function (values) {
                        setInputs([timeline[Number(values[0])], timeline[Number(values[1])]]);
                        setAccumulators(values);
                    });
                } else {
                    showToast("Timeline has only one entry!", "info");
                }

                function setInputs(values) {
                    if (values[0] === 0) {
                        document.getElementById("fromTimeline").value = "???";
                    } else {
                        document.getElementById("fromTimeline").value = new Date(Number(values[0])).toLocaleString();
                    }
                    document.getElementById("toTimeline").value = new Date(Number(values[1])).toLocaleString();
                }

                function setAccumulators(values) {
                    let matched = false;
                    accs.childNodes.forEach(option => {
                        if (option.value === "default") return;
                        const match = option.value.match(/accumulator-(\d+)-(\d+)/);
                        if (match) {
                            const [_, accFrom, accTo] = match;
                            const fromIndex = timeline.indexOf(Number(accFrom)) - 1;
                            const toIndex = timeline.indexOf(Number(accTo));
                            if (fromIndex === Number(values[0]) && toIndex === Number(values[1])) {
                                matched = true;
                                accs.value = option.value;
                            }
                        }
                    });
                    if (!matched) accs.value = "default";
                }

                setInputs([timeline[0], timeline[timeline.length - 1]]);
                setAccumulators([0, timeline.length - 1]);

                accs.addEventListener('change', function () {
                    const selectedAcc = this.value;
                    const match = selectedAcc.match(/accumulator-(\d+)-(\d+)/);
                    if (match) {
                        const [_, accFrom, accTo] = match;
                        if (timeline.length !== 1) {
                            const fromIndex = timeline.indexOf(Number(accFrom)) - 1;
                            const toIndex = timeline.indexOf(Number(accTo));
                            slider.noUiSlider.set([fromIndex, toIndex]);
                        }
                        setInputs([accFrom, accTo])
                    } else {
                        if (selectedAcc === "default" && timeline.length > 1) {
                            slider.noUiSlider.set([0, timeline.length - 1]);
                            setInputs([timeline[0], timeline[timeline.length - 1]])
                            return;
                        } else if (selectedAcc === "default" && timeline.length === 1) {
                            showToast("Timeline has only one entry!", "info");
                            setInputs([timeline[0], timeline[timeline.length - 1]])
                            return;
                        }
                        showToast("Invalid accumulator format!", "error");
                        return;
                    }
                });
            });
    }
});
