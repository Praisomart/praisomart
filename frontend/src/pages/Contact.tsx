import Navbar from "@/components/Navbar";
import Footer from "@/components/Footer";
import { Mail, Phone, MessageCircle, Send } from "lucide-react";
import { motion } from "framer-motion";

const SUPPORT_EMAIL = "praisomart@gmail.com";
const SUPPORT_PHONE = "+91 95669 87450";
const WHATSAPP_URL = "https://wa.me/919566987450";

const Contact = () => {
  const handleEmailSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const name = String(form.get("name") || "").trim();
    const senderEmail = String(form.get("email") || "").trim();
    const message = String(form.get("message") || "").trim();
    if (!name || !senderEmail || !message) return;

    const subject = encodeURIComponent("Praisomart website enquiry");
    const body = encodeURIComponent(
      "Name: " + name + "\nEmail: " + senderEmail + "\n\nMessage:\n" + message
    );
    // This opens the customer's configured email application; it does not send mail from the website.
    window.location.href = `mailto:${SUPPORT_EMAIL}?subject=${subject}&body=${body}`;
  };

  return (
    <div className="min-h-screen bg-background flex flex-col">
      <Navbar />
      <main className="flex-1 container mx-auto py-20 px-4">
        <div className="max-w-5xl mx-auto">
          <motion.div
            className="text-center mb-12"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
          >
            <h1 className="text-4xl md:text-5xl font-display font-bold mb-4">Contact Us</h1>
            <p className="text-muted-foreground max-w-2xl mx-auto">
              Questions about a product, delivery or an order? Contact Praisomart directly.
            </p>
          </motion.div>

          <div className="grid md:grid-cols-2 gap-8">
            <section className="bg-card p-8 rounded-3xl border shadow-sm space-y-7">
              <h2 className="text-2xl font-display font-semibold">Get In Touch</h2>
              <div className="flex items-start gap-4">
                <div className="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center shrink-0">
                  <Phone className="text-primary" size={20} />
                </div>
                <div>
                  <h3 className="font-semibold mb-1">Phone / WhatsApp</h3>
                  <a href="tel:+919566987450" className="text-sm text-primary hover:underline">{SUPPORT_PHONE}</a>
                  <p className="text-xs text-muted-foreground mt-1">Call or message us on WhatsApp.</p>
                </div>
              </div>
              <div className="flex items-start gap-4">
                <div className="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center shrink-0">
                  <Mail className="text-primary" size={20} />
                </div>
                <div>
                  <h3 className="font-semibold mb-1">Email</h3>
                  <a href={`mailto:${SUPPORT_EMAIL}`} className="text-sm text-primary hover:underline">{SUPPORT_EMAIL}</a>
                  <p className="text-xs text-muted-foreground mt-1">For order, product and privacy enquiries.</p>
                </div>
              </div>
              <a href={WHATSAPP_URL} target="_blank" rel="noreferrer" className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#128C7E] px-5 py-3 font-semibold text-white hover:opacity-90">
                <MessageCircle size={18}/> Chat on WhatsApp
              </a>
            </section>

            <form onSubmit={handleEmailSubmit} className="bg-card p-8 rounded-3xl border shadow-sm space-y-5">
              <h2 className="text-2xl font-display font-semibold">Send an Email</h2>
              <p className="text-sm text-muted-foreground">Complete the form and your email application will open with the message addressed to Praisomart.</p>
              <div>
                <label htmlFor="contact-name" className="block text-sm font-medium mb-2">Your Name</label>
                <input id="contact-name" name="name" required maxLength={100} className="w-full px-4 py-3 rounded-xl border bg-background" placeholder="Your name" />
              </div>
              <div>
                <label htmlFor="contact-email" className="block text-sm font-medium mb-2">Email Address</label>
                <input id="contact-email" name="email" type="email" required maxLength={254} className="w-full px-4 py-3 rounded-xl border bg-background" placeholder="you@example.com" />
              </div>
              <div>
                <label htmlFor="contact-message" className="block text-sm font-medium mb-2">Message</label>
                <textarea id="contact-message" name="message" required maxLength={4000} className="w-full px-4 py-3 rounded-xl border bg-background min-h-[140px]" placeholder="How can we help?" />
              </div>
              <button type="submit" className="w-full py-3 bg-primary text-primary-foreground rounded-xl font-medium flex items-center justify-center gap-2 hover:bg-primary/90 transition-colors">
                <Send size={18}/> Open Email
              </button>
            </form>
          </div>
        </div>
      </main>
      <Footer />
    </div>
  );
};

export default Contact;
