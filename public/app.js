const API_URL = '/api/contacts';

// DOM Elements
const form = document.getElementById('contactForm');
const contactIdInput = document.getElementById('contactId');
const nameInput = document.getElementById('name');
const phoneInput = document.getElementById('phone');
const emailInput = document.getElementById('email');
const saveBtn = document.getElementById('saveBtn');
const cancelBtn = document.getElementById('cancelBtn');
const formTitle = document.getElementById('formTitle');
const searchInput = document.getElementById('searchInput');
const sortBtn = document.getElementById('sortBtn');
const sortLabel = document.getElementById('sortLabel');
const contactsContainer = document.getElementById('contactsContainer');

let currentSort = 'asc';

// Interactive Particle Background Logic
const canvas = document.getElementById('particles');
const ctx = canvas.getContext('2d');
let width = canvas.width = window.innerWidth;
let height = canvas.height = window.innerHeight;

let particlesArray = [];
const mouse = { x: null, y: null, radius: 150 };

window.addEventListener('mousemove', (e) => {
    mouse.x = e.x;
    mouse.y = e.y;
});

class Particle {
    constructor() {
        this.x = Math.random() * width;
        this.y = Math.random() * height;
        this.size = Math.random() * 2 + 1;
        this.speedX = Math.random() * 1 - 0.5;
        this.speedY = Math.random() * 1 - 0.5;
        this.color = Math.random() > 0.5 ? '#00f3ff' : '#b537f2';
    }
    update() {
        this.x += this.speedX;
        this.y += this.speedY;
        if (this.x < 0 || this.x > width) this.speedX *= -1;
        if (this.y < 0 || this.y > height) this.speedY *= -1;

        let dx = mouse.x - this.x;
        let dy = mouse.y - this.y;
        let distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < mouse.radius) {
            const forceDirectionX = dx / distance;
            const forceDirectionY = dy / distance;
            const force = (mouse.radius - distance) / mouse.radius;
            this.x -= forceDirectionX * force * 3;
            this.y -= forceDirectionY * force * 3;
        }
    }
    draw() {
        ctx.fillStyle = this.color;
        ctx.beginPath();
        ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2);
        ctx.fill();
    }
}

function initParticles() {
    particlesArray = [];
    const numberOfParticles = (width * height) / 8000;
    for (let i = 0; i < numberOfParticles; i++) {
        particlesArray.push(new Particle());
    }
}

function connectParticles() {
    for (let a = 0; a < particlesArray.length; a++) {
        for (let b = a; b < particlesArray.length; b++) {
            let dx = particlesArray[a].x - particlesArray[b].x;
            let dy = particlesArray[a].y - particlesArray[b].y;
            let distance = dx * dx + dy * dy;
            if (distance < (width / 7) * (height / 7)) {
                let opacityValue = 1 - (distance / 20000);
                ctx.strokeStyle = `rgba(0, 243, 255, ${opacityValue})`;
                ctx.lineWidth = 1;
                ctx.beginPath();
                ctx.moveTo(particlesArray[a].x, particlesArray[a].y);
                ctx.lineTo(particlesArray[b].x, particlesArray[b].y);
                ctx.stroke();
            }
        }
    }
}

function animateParticles() {
    ctx.clearRect(0, 0, width, height);
    for (let i = 0; i < particlesArray.length; i++) {
        particlesArray[i].update();
        particlesArray[i].draw();
    }
    connectParticles();
    requestAnimationFrame(animateParticles);
}

window.addEventListener('resize', () => {
    width = canvas.width = window.innerWidth;
    height = canvas.height = window.innerHeight;
    initParticles();
});

initParticles();
animateParticles();

// Typing Effect for Header
const textToType = "PHONEBOOK";
const typingHeader = document.getElementById('typingHeader');
if (typingHeader) {
    let typingIndex = 0;
    typingHeader.textContent = '';
    function typeWriter() {
        if (typingIndex < textToType.length) {
            typingHeader.textContent += textToType.charAt(typingIndex);
            typingIndex++;
            setTimeout(typeWriter, 150);
        }
    }
    setTimeout(typeWriter, 500);
}

// Application Logic
async function fetchContacts(search = '', sort = currentSort) {
    let url = `${API_URL}?sort=${sort}`;
    if (search) url += `&search=${encodeURIComponent(search)}`;
    
    try {
        const res = await fetch(url);
        const data = await res.json();
        renderContacts(data);
    } catch (err) {
        console.error('Error fetching contacts:', err);
    }
}

function updateStats(totalContacts) {
    const totalEl = document.getElementById('totalContacts');
    if (totalEl) totalEl.textContent = totalContacts;
    
    const circle = document.querySelector('.progress-ring__circle');
    if (circle) {
        const radius = circle.r.baseVal.value;
        const circumference = radius * 2 * Math.PI;
        circle.style.strokeDasharray = `${circumference} ${circumference}`;
        
        // Let's assume max scale is 50 for a full circle
        const percentage = Math.min(totalContacts / 50, 1);
        const offset = circumference - percentage * circumference;
        circle.style.strokeDashoffset = offset;
    }
}

function renderContacts(contacts) {
    updateStats(contacts.length);

    if (contacts.length === 0) {
        contactsContainer.innerHTML = `
            <div class="empty-state">
                <i class="fa-solid fa-user-slash"></i>
                <p>No contacts found</p>
            </div>
        `;
        return;
    }

    contactsContainer.innerHTML = contacts.map(c => `
        <div class="contact-card">
            <div class="contact-info">
                <h3>${c.name}</h3>
                <p><i class="fa-solid fa-phone"></i> ${c.phone}</p>
                ${c.email ? `<p><i class="fa-solid fa-envelope"></i> ${c.email}</p>` : ''}
            </div>
            <div class="contact-actions">
                <button class="icon-btn edit" onclick="editContact('${c.id}')"><i class="fa-solid fa-pen-to-square"></i></button>
                <button class="icon-btn delete" onclick="deleteContact('${c.id}', this)"><i class="fa-solid fa-trash"></i></button>
            </div>
        </div>
    `).join('');

    // Add 3D Tilt Logic
    document.querySelectorAll('.contact-card').forEach(card => {
        card.addEventListener('mousemove', (e) => {
            const rect = card.getBoundingClientRect();
            const x = e.clientX - rect.left;
            const y = e.clientY - rect.top;
            
            const centerX = rect.width / 2;
            const centerY = rect.height / 2;
            
            const rotateX = ((y - centerY) / centerY) * -15;
            const rotateY = ((x - centerX) / centerX) * 15;
            
            card.style.transform = `perspective(1000px) rotateX(${rotateX}deg) rotateY(${rotateY}deg)`;
        });
        
        card.addEventListener('mouseleave', () => {
            card.style.transform = `perspective(1000px) rotateX(0deg) rotateY(0deg)`;
        });
    });
}

async function saveContact(e) {
    e.preventDefault();
    const id = contactIdInput.value;
    const contact = {
        name: nameInput.value,
        phone: phoneInput.value,
        email: emailInput.value
    };

    // Phone validation: must start with +91 and have up to 10 digits after it
    // Using regex to check formatting, allowing optional spaces after +91
    if (!/^\+91\s*\d{1,10}$/.test(contact.phone)) {
        alert("Phone number must start with +91 followed by up to 10 digits.");
        return;
    }

    if (contact.email && !contact.email.toLowerCase().endsWith('@gmail.com')) {
        alert("Email must be a @gmail.com address.");
        return;
    }

    try {
        if (id) {
            await fetch(`${API_URL}/${id}`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(contact)
            });
        } else {
            await fetch(API_URL, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(contact)
            });
        }
        resetForm();
        fetchContacts(searchInput.value, currentSort);
    } catch (err) {
        console.error('Error saving contact:', err);
    }
}

async function editContact(id) {
    try {
        const res = await fetch(`${API_URL}/${id}`);
        const contact = await res.json();
        
        contactIdInput.value = contact.id;
        nameInput.value = contact.name;
        phoneInput.value = contact.phone;
        emailInput.value = contact.email;
        
        formTitle.innerHTML = '<i class="fa-solid fa-pen-to-square"></i> Edit Contact';
        cancelBtn.classList.remove('hidden');
    } catch (err) {
        console.error('Error fetching contact:', err);
    }
}

async function deleteContact(id, element) {
    if (!confirm('Are you sure you want to delete this contact?')) return;
    
    if (element) {
        element.closest('.contact-card').classList.add('exiting');
    }
    
    setTimeout(async () => {
        try {
            await fetch(`${API_URL}/${id}`, { method: 'DELETE' });
            if (contactIdInput.value === id) resetForm();
            fetchContacts(searchInput.value, currentSort);
        } catch (err) {
            console.error('Error deleting contact:', err);
        }
    }, 400); // Wait for exit animation
}

function resetForm() {
    form.reset();
    contactIdInput.value = '';
    formTitle.innerHTML = '<i class="fa-solid fa-user-plus"></i> New Contact';
    cancelBtn.classList.add('hidden');
}

// Event Listeners
form.addEventListener('submit', saveContact);
cancelBtn.addEventListener('click', resetForm);

searchInput.addEventListener('input', (e) => {
    fetchContacts(e.target.value, currentSort);
});

sortBtn.addEventListener('click', () => {
    currentSort = currentSort === 'asc' ? 'desc' : 'asc';
    sortLabel.textContent = currentSort === 'asc' ? 'A-Z' : 'Z-A';
    fetchContacts(searchInput.value, currentSort);
});

// Initial load
fetchContacts();
