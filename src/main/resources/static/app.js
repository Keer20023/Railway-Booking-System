
const API_URL = "/api";

// Passenger Login elements
const loginForm = document.getElementById("loginForm");
const loginMessage = document.getElementById("loginMessage");
const logoutButton = document.getElementById("logoutButton");

// Store logged-in passenger ID
let loggedInUserId = null;

// Get train elements
const trainSelect = document.getElementById("trainSelect");
const searchForm = document.getElementById("searchForm");
const searchResults = document.getElementById("searchResults");
// My Booking Section
const bookingsList = document.getElementById("bookingsList");

// Store trains received from backend
let trains = [];

// Load trains from Spring Boot backend
async function loadTrains() {
    try {
        const response = await fetch(`${API_URL}/trains`);

        if (!response.ok) {
            throw new Error("Unable to load trains");
        }

        trains = await response.json();

        trainSelect.innerHTML =
            '<option value="">Select Train</option>';

        trains.forEach(train => {
            const option = document.createElement("option");

            option.value = train.trainId;
            option.textContent =
                `${train.trainNumber} - ${train.trainName} (${train.source} to ${train.destination})`;

            trainSelect.appendChild(option);
        });

        console.log("Trains loaded successfully:", trains);

    } catch (error) {
        console.error("Train loading error:", error);
        searchResults.textContent =
            "Unable to load trains. Please check the backend.";
    }
}

// Search trains by source and destination
searchForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const from = document.getElementById("fromStation")
        .value.trim().toLowerCase();

    const to = document.getElementById("toStation")
        .value.trim().toLowerCase();

    searchResults.innerHTML = "";

    const matchingTrains = trains.filter(train =>
        train.source.toLowerCase() === from &&
        train.destination.toLowerCase() === to
    );

    if (matchingTrains.length === 0) {
        searchResults.textContent = "No trains found!";
        return;
    }

    matchingTrains.forEach(train => {
        const card = document.createElement("div");
        card.className = "result-card";

        const details = document.createElement("p");
        details.textContent =
            `${train.trainNumber} - ${train.trainName} | ` +
            `${train.source} to ${train.destination} | ` +
            `Departure: ${train.departureTime} | ` +
            `Arrival: ${train.arrivalTime} | ` +
            `Available Seats: ${train.availableSeats}`;

        const selectButton = document.createElement("button");
        selectButton.textContent = "Select Train";

        selectButton.addEventListener("click", function() {
            trainSelect.value = train.trainId;

            document.getElementById("booking").scrollIntoView({
                behavior: "smooth"
            });
        });

        card.appendChild(details);
        card.appendChild(selectButton);

        searchResults.appendChild(card);
    });
});

// Load trains when the page opens
loadTrains();

// Passenger registration elements
const bookingForm = document.getElementById("bookingForm");
const bookingConfirmation = document.getElementById("bookingConfirmation");

// Store registered passenger ID
let registeredUserId = null;

// Register passenger using Spring Boot API
async function registerPassenger() {

    const passenger = {
        name: document.getElementById("passengerName").value.trim(),
        email: document.getElementById("passengerEmail").value.trim(),
        phone: document.getElementById("passengerPhone").value.trim(),
        password: document.getElementById("passengerPassword").value
    };

    try {
        const response = await fetch(`${API_URL}/users`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(passenger)
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Registration failed");
        }

        registeredUserId = result.userId;

        return result.userId;

    } catch (error) {
        bookingConfirmation.textContent = error.message;
        bookingConfirmation.className = "error";
        return null;
    }
}

// Handle passenger registration and ticket booking

bookingForm.addEventListener("submit", async function(event) {

    event.preventDefault();

    let userId = loggedInUserId;

    // If passenger is already logged in, use that account
    if (userId !== null) {
        bookingConfirmation.textContent = "Booking your ticket...";
    } else {
        // Otherwise, register a new passenger
        bookingConfirmation.textContent = "Registering passenger...";
        userId = await registerPassenger();

        if (userId === null) {
            return;
        }

        bookingConfirmation.textContent = "Passenger registered! Booking ticket...";
    }

    await createBooking(userId);
});

// Create railway ticket booking
async function createBooking(userId) {

    const trainId = Number(trainSelect.value);

    const selectedTrain = trains.find(
        train => train.trainId === trainId
    );

    if (!selectedTrain) {
        bookingConfirmation.textContent = "Please select a train.";
        bookingConfirmation.className = "error";
        return;
    }

    const date = document.getElementById("journeyDate").value;

    const departureTime = selectedTrain.departureTime.length === 5
        ? selectedTrain.departureTime + ":00"
        : selectedTrain.departureTime;

    const booking = {
        userId: userId,
        trainId: trainId,
        source: selectedTrain.source,
        destination: selectedTrain.destination,
        journeyDate: date + "T" + departureTime,
        seatClass: document.getElementById("seatClass").value,
        numberOfSeats: Number(
            document.getElementById("numberOfSeats").value
        )
    };

    try {
        const response = await fetch(`${API_URL}/bookings`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(booking)
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Booking failed");
        }

        bookingConfirmation.textContent =
            "Ticket booked successfully! Booking ID: " + result.bookingId;

        bookingConfirmation.className = "success";
        await loadMyBookings(userId);

    } catch (error) {
        bookingConfirmation.textContent = error.message;
        bookingConfirmation.className = "error";
    }
}

// Load passenger's bookings
async function loadMyBookings(userId) {

    try {
       
        const response = await fetch(
       `${API_URL}/bookings/user/${userId}`
        
    );

       if (!response.ok) {
           throw new Error("Unable to load your bookings");
        }

       const allBookings = await response.json();

       const myBookings = allBookings;

        bookingsList.innerHTML = "";

        if (myBookings.length === 0) {
            bookingsList.textContent = "No bookings found.";
            return;
        }

        myBookings.forEach(booking => {

            const card = document.createElement("div");
            card.className = "booking-card";

            const train = trains.find(
                item => item.trainId === booking.trainId
            );

            card.innerHTML = `
                <h3>Booking ID: ${booking.bookingId}</h3>
                <p>Train: ${train ? train.trainName : booking.trainId}</p>
                <p>Route: ${booking.source} to ${booking.destination}</p>
                <p>Journey Date: ${booking.journeyDate}</p>
                <p>Class: ${booking.seatClass}</p>
                <p>Seats: ${booking.numberOfSeats}</p>
                <p>Total Amount: ₹${booking.totalAmount}</p>
                <p>Status: ${booking.bookingStatus}</p>
            `;

            if (booking.bookingStatus === "CANCELLED") {
                card.classList.add("cancelled");
            }

            // Add Cancel button only for confirmed bookings
            if (booking.bookingStatus === "CONFIRMED") {

                const cancelButton = document.createElement("button");
                cancelButton.textContent = "Cancel Booking";

                cancelButton.addEventListener("click", async function() {

                    const confirmCancel = confirm(
                        "Are you sure you want to cancel this booking?"
                    );

                    if (!confirmCancel) {
                        return;
                    }

                    try {
                        const cancelResponse = await fetch(
                            `${API_URL}/bookings/cancel/${booking.bookingId}/${loggedInUserId}`,
                            { method: "PUT" }
                        );

                        const result = await cancelResponse.json();

                        if (!cancelResponse.ok) {
                            throw new Error(
                                result.message || "Cancellation failed"
                            );
                        }

                        alert("Booking cancelled successfully!");

                        await loadMyBookings(loggedInUserId);

                    } catch (error) {
                        alert(error.message);
                    }
                });

                card.appendChild(cancelButton);
            }

            // Add View Ticket button
            const ticketButton = document.createElement("button");
            ticketButton.textContent = "View Ticket";

            ticketButton.addEventListener("click", function() {
                openTicketModal(booking.bookingId);
            });

            card.appendChild(ticketButton);


            bookingsList.appendChild(card);
        });

    } catch (error) {
        bookingsList.textContent = error.message;
    }
}



// Handle passenger login
loginForm.addEventListener("submit", async function(event) {

    event.preventDefault();

    loginMessage.textContent = "Logging in...";
    loginMessage.className = "";

    const loginDetails = {
        email: document.getElementById("loginEmail").value.trim(),
        password: document.getElementById("loginPassword").value
    };

    try {
        const response = await fetch(`${API_URL}/users/login`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(loginDetails)
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Login failed");
        }

        loggedInUserId = result.userId;
        logoutButton.hidden = false;

        loginMessage.textContent =
            "Welcome, " + result.name + "! Login successful.";

        loginMessage.className = "success";

        loginForm.reset();

        await loadMyBookings(loggedInUserId);

    } catch (error) {
        loginMessage.textContent = error.message;
        loginMessage.className = "error";
    }
});


// Handle passenger logout
logoutButton.addEventListener("click", function() {

    // Clear logged-in passenger ID
    loggedInUserId = null;

    // Hide Logout button
    logoutButton.hidden = true;

    // Clear login message
    loginMessage.textContent = "You have logged out successfully.";
    loginMessage.className = "success";

    // Clear login form
    loginForm.reset();

    // Clear My Bookings
    bookingsList.innerHTML = "";
});

// Print Ticket
document.getElementById("printTicketButton").addEventListener("click", function() {
    window.print();
});

// Close Ticket
document.getElementById("closeTicketButton").addEventListener("click", function() {
    document.getElementById("ticketModal").hidden = true;
});

// Download Ticket as PDF
document.getElementById("downloadTicketButton")
    .addEventListener("click", async function() {

        const ticketElement = document.querySelector(".ticket-content");
        // Temporarily remove height restrictions for PDF generation
        const originalMaxHeight = ticketElement.style.maxHeight;
        const originalOverflow = ticketElement.style.overflow;

        ticketElement.style.maxHeight = "none";
        ticketElement.style.overflow = "visible";

        if (!ticketElement || !ticketElement.querySelector("#ticketDetails").innerHTML.trim()) {
            alert("Please open a ticket before downloading.");
            return;
        }

        const button = this;
        button.disabled = true;
        button.textContent = "Preparing PDF...";

        try {
            await document.fonts.ready;
            // Apply clean PDF export styling
            ticketElement.classList.add("pdf-export");

            const options = {
                margin: 10,
                filename: "Railway_Ticket.pdf",
                image: {
                    type: "jpeg",
                    quality: 0.98
                },
                html2canvas: {
    scale: 1.5,
    useCORS: true,
    backgroundColor: "#ffffff",
    logging: false,
    scrollY: 0,

    onclone: function(clonedDocument) {

        clonedDocument.getElementById("printTicketButton").style.display = "none";
        clonedDocument.getElementById("downloadTicketButton").style.display = "none";
        clonedDocument.getElementById("closeTicketButton").style.display = "none";

        const qr = clonedDocument.getElementById("ticketQrCode");

        if (qr) {
            qr.style.margin = "15px auto";
            qr.style.textAlign = "center";

            const image = qr.querySelector("img");

            if (image) {
                image.style.width = "160px";
                image.style.height = "160px";
            }
        }
    }
},
                jsPDF: {
                    unit: "mm",
                    format: "a4",
                    orientation: "portrait"
                }
            };

            await html2pdf()
                .set(options)
                .from(ticketElement)
                .save();

            // Restore original styles
            ticketElement.style.maxHeight = originalMaxHeight;
            ticketElement.style.overflow = originalOverflow;

        } catch (error) {
            console.error("PDF download error:", error);
            alert("Unable to download ticket. Please check the browser console.");
        } finally {
    // Remove PDF export styling
    ticketElement.classList.remove("pdf-export");

    ticketElement.style.maxHeight = originalMaxHeight;
    ticketElement.style.overflow = originalOverflow;

    button.disabled = false;
    button.textContent = "Download Ticket PDF";
}
    });

// Open Electronic Reservation Ticket modal by booking ID
async function openTicketModal(bookingId) {
    try {
        const response = await fetch(
            `${API_URL}/bookings/${bookingId}/ticket`
        );

        const ticket = await response.json();

        if (!response.ok) {
            throw new Error(
                ticket.message || "Unable to load ticket"
            );
        }

        const ticketDetails = document.getElementById("ticketDetails");

        const bookingReference =
            `RBS-${String(ticket.bookingId).padStart(6, "0")}`;

        const journeyDate = new Date(ticket.journeyDate);

        const formattedJourneyDate = new Intl.DateTimeFormat("en-IN", {
            day: "2-digit",
            month: "long",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit",
            hour12: true
        }).format(journeyDate);

        ticketDetails.innerHTML = `
    <h3>Booking Reference: ${bookingReference}</h3>

    <p><strong>Booking ID:</strong> ${ticket.bookingId}</p>
    <p><strong>Passenger:</strong> ${ticket.passengerName}</p>
    <p><strong>Email:</strong> ${ticket.passengerEmail}</p>

    <hr>

    <p><strong>Train:</strong> ${ticket.trainName}</p>
    <p><strong>Train Number:</strong> ${ticket.trainNumber}</p>
    <p><strong>Route:</strong> ${ticket.source} to ${ticket.destination}</p>
    <p><strong>Journey Date:</strong> ${formattedJourneyDate}</p>

    <hr>

    <p><strong>Class:</strong> ${ticket.seatClass}</p>
    <p><strong>Seats:</strong> ${ticket.numberOfSeats}</p>
    <p><strong>Total Amount:</strong> ₹${ticket.totalAmount}</p>
    <p><strong>Status:</strong> ${ticket.bookingStatus}</p>
`;

        const qrContainer = document.getElementById("ticketQrCode");
        qrContainer.innerHTML = "";

        const qrData =
            "Booking: " + bookingReference + "\n" +
            "Passenger: " + ticket.passengerName + "\n" +
            "Train: " + ticket.trainNumber + " - " + ticket.trainName + "\n" +
            "Route: " + ticket.source + " to " + ticket.destination + "\n" +
            "Date: " + formattedJourneyDate + "\n" +
            "Seats: " + ticket.numberOfSeats + "\n" +
            "Amount: Rs. " + ticket.totalAmount + "\n" +
            "Status: " + ticket.bookingStatus;

        new QRCode(qrContainer, {
            text: qrData,
            width: 250,
            height: 250
        });
        document.getElementById("ticketModal").hidden = false;

    } catch (error) {
        alert(error.message);
    }
}

// ---------------- AI Chatbot Widget ----------------
const chatbotToggle = document.getElementById("chatbotToggle");
const chatbotWindow = document.getElementById("chatbotWindow");
const chatbotClose = document.getElementById("chatbotClose");
const chatbotMessages = document.getElementById("chatbotMessages");
const chatbotForm = document.getElementById("chatbotForm");
const chatbotInput = document.getElementById("chatbotInput");
const chatbotSendBtn = document.getElementById("chatbotSendBtn");
const chatbotModeBadge = document.getElementById("chatbotModeBadge");
const chatbotSuggestions = document.getElementById("chatbotSuggestions");

const chatHistory = [];
let chatbotInitialized = false;

async function initChatbotStatus() {
    try {
        const res = await fetch(`${API_URL}/chat/status`);
        if (res.ok) {
            const data = await res.json();
            chatbotModeBadge.textContent = data.geminiConfigured
                ? "Gemini AI"
                : "Smart Assistant";
        }
    } catch (err) {
        console.warn("Unable to check chatbot status:", err);
    }
}

function formatChatText(text) {
    const escaped = String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
    return escaped
        .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>")
        .replace(/`([^`]+)`/g, "<code>$1</code>")
        .replace(/\n/g, "<br>");
}

function appendChatMessage(role, text, action) {
    const bubble = document.createElement("div");
    bubble.className = `chat-msg ${role}`;

    const content = document.createElement("div");
    content.innerHTML = formatChatText(text);
    bubble.appendChild(content);

    if (role === "assistant" && action && action.type && action.type !== "NONE") {
        const actionBtn = document.createElement("button");
        actionBtn.type = "button";
        actionBtn.className = "chat-action-btn";
        actionBtn.textContent = action.label || "Apply";
        actionBtn.addEventListener("click", () => executeChatAction(action));
        bubble.appendChild(document.createElement("br"));
        bubble.appendChild(actionBtn);
    }

    chatbotMessages.appendChild(bubble);
    chatbotMessages.scrollTop = chatbotMessages.scrollHeight;
    return bubble;
}

async function executeChatAction(action) {
    switch (action.type) {
        case "PREFILL_BOOKING": {
            if (action.trainId) {
                trainSelect.value = String(action.trainId);
            }
            if (action.seatClass) {
                document.getElementById("seatClass").value = action.seatClass;
            }
            if (action.numberOfSeats) {
                document.getElementById("numberOfSeats").value = String(action.numberOfSeats);
            }
            if (action.journeyDate) {
                document.getElementById("journeyDate").value = action.journeyDate;
            }
            document.getElementById("booking").scrollIntoView({ behavior: "smooth" });
            break;
        }
        case "SHOW_BOOKINGS": {
            if (loggedInUserId !== null) {
                await loadMyBookings(loggedInUserId);
            }
            document.getElementById("myBookings").scrollIntoView({ behavior: "smooth" });
            break;
        }
        case "VIEW_TICKET": {
            if (action.bookingId) {
                await openTicketModal(action.bookingId);
            }
            break;
        }
        case "CANCEL_BOOKING": {
            if (loggedInUserId === null || !action.bookingId) {
                appendChatMessage("assistant", "Please log in first to cancel a booking.", null);
                return;
            }
            const confirmed = confirm(`Cancel Booking #${action.bookingId}?`);
            if (!confirmed) {
                return;
            }
            try {
                const res = await fetch(
                    `${API_URL}/bookings/cancel/${action.bookingId}/${loggedInUserId}`,
                    { method: "PUT" }
                );
                const result = await res.json();
                if (!res.ok) {
                    throw new Error(result.message || "Cancellation failed");
                }
                await loadMyBookings(loggedInUserId);
                await loadTrains();
                appendChatMessage(
                    "assistant",
                    `Booking **#${action.bookingId}** has been cancelled and seats were restored.`,
                    null
                );
            } catch (err) {
                appendChatMessage("assistant", err.message, null);
            }
            break;
        }
    }
}

async function sendChatMessage(rawText) {
    const message = rawText.trim();
    if (!message) {
        return;
    }

    appendChatMessage("user", message, null);
    const historySnapshot = chatHistory.slice(-8);
    chatHistory.push({ role: "user", text: message });
    chatbotInput.value = "";
    chatbotSendBtn.disabled = true;

    const typingBubble = appendChatMessage("assistant", "Thinking...", null);

    try {
        const response = await fetch(`${API_URL}/chat`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                message: message,
                userId: loggedInUserId,
                history: historySnapshot
            })
        });

        const data = await response.json();
        typingBubble.remove();

        if (!response.ok) {
            throw new Error(data.message || "Chat request failed");
        }

        if (data.mode === "GEMINI_AI") {
            chatbotModeBadge.textContent = "Gemini AI";
        }

        appendChatMessage("assistant", data.reply, data.action);
        chatHistory.push({ role: "assistant", text: data.reply });
    } catch (error) {
        typingBubble.remove();
        appendChatMessage("assistant", "Sorry, I couldn't reach the assistant right now: " + error.message, null);
    } finally {
        chatbotSendBtn.disabled = false;
        chatbotInput.focus();
    }
}

chatbotToggle.addEventListener("click", function() {
    const willOpen = chatbotWindow.hidden;
    chatbotWindow.hidden = !willOpen;
    if (willOpen) {
        if (!chatbotInitialized) {
            chatbotInitialized = true;
            initChatbotStatus();
            appendChatMessage(
                "assistant",
                "Hi! I'm your Railway AI Assistant. Ask me to search trains, check seat availability, calculate fares, or help with your bookings and tickets.",
                null
            );
        }
        chatbotInput.focus();
    }
});

chatbotClose.addEventListener("click", function() {
    chatbotWindow.hidden = true;
});

chatbotForm.addEventListener("submit", function(event) {
    event.preventDefault();
    sendChatMessage(chatbotInput.value);
});

chatbotSuggestions.addEventListener("click", function(event) {
    const btn = event.target.closest(".chip-btn");
    if (btn && btn.dataset.prompt) {
        sendChatMessage(btn.dataset.prompt);
    }
});