import { motion } from "framer-motion";
import { ArrowLeft, ShieldCheck, Camera, MessageSquare, Mail, MessageCircle } from "lucide-react";
import { Link } from "react-router-dom";
import Navbar from "@/components/Navbar";
import Footer from "@/components/Footer";

const SUPPORT_EMAIL = "praisomart@gmail.com";
const WHATSAPP_URL = "https://wa.me/919566987450?text=" + encodeURIComponent("Hello Praisomart, I need help with a damaged item. My order number is: ");

const ReturnPolicy = () => {
  const sections = [
    {
      icon: ShieldCheck,
      title: "Damaged Items Only — Report Within 7 Days",
      description: "A return or replacement request may be raised only when an item arrives damaged. Contact Praisomart within 7 calendar days from the delivery date. Change-of-mind returns, fit or preference changes are not covered by this policy.",
    },
    {
      icon: Camera,
      title: "Evidence Required",
      description: "Please share your order number, a short description of the damage and clear photographs of the affected item and its packaging. Keep the item and packaging until support has reviewed the request.",
    },
    {
      icon: MessageSquare,
      title: "Review and Resolution",
      description: "Our support team will review the request and confirm whether it qualifies. The team will then explain the available next steps for return, replacement or refund. A return or refund is not confirmed until Praisomart approves the claim.",
    },
  ];

  return (
    <div className="min-h-screen bg-background flex flex-col font-sans">
      <Navbar />
      <main className="flex-1 container mx-auto py-16 px-4 max-w-4xl">
        <Link to="/" className="inline-flex items-center gap-2 text-sm font-semibold text-muted-foreground hover:text-primary transition-colors mb-10 group">
          <ArrowLeft size={16} className="group-hover:-translate-x-1 transition-transform" />
          <span>BACK TO HOME</span>
        </Link>

        <div className="text-center mb-12 space-y-4">
          <motion.div initial={{ scale: 0 }} animate={{ scale: 1 }} className="inline-flex items-center gap-1.5 px-4 py-1.5 rounded-full bg-primary/5 border border-primary/10 text-primary text-xs font-bold uppercase tracking-wider mb-2">
            <ShieldCheck size={13} className="text-gold" />
            <span>Praisomart Customer Care</span>
          </motion.div>
          <h1 className="font-display text-4xl sm:text-5xl font-bold tracking-tight text-foreground">Damage Return Policy</h1>
          <p className="text-muted-foreground max-w-xl mx-auto text-sm sm:text-base">
            Please inspect your order when it arrives. Report delivery damage within 7 calendar days.
          </p>
        </div>

        <div className="grid gap-6 mb-10">
          {sections.map((section, idx) => {
            const Icon = section.icon;
            return (
              <motion.section key={section.title} initial={{ opacity: 0, y: 20 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} transition={{ delay: idx * 0.08 }} className="flex flex-col sm:flex-row gap-5 p-7 rounded-3xl border bg-card shadow-sm">
                <div className="w-14 h-14 rounded-2xl bg-primary/5 text-primary flex items-center justify-center shrink-0"><Icon size={24}/></div>
                <div className="space-y-2">
                  <h2 className="font-display text-xl font-bold">{section.title}</h2>
                  <p className="text-muted-foreground text-sm leading-relaxed">{section.description}</p>
                </div>
              </motion.section>
            );
          })}
        </div>

        <div className="rounded-3xl border bg-secondary/20 p-6 mb-10">
          <h2 className="font-semibold text-lg mb-2">How to report damage</h2>
          <ol className="list-decimal pl-5 space-y-2 text-sm text-muted-foreground">
            <li>Contact support within 7 calendar days of delivery.</li>
            <li>Include your order number and registered phone or email.</li>
            <li>Attach clear photographs showing the damage and packaging.</li>
            <li>Wait for support to review and confirm the next steps before sending an item back.</li>
          </ol>
        </div>

        <div className="p-9 rounded-3xl bg-[#0B3D2E] text-white text-center border border-gold/30">
          <h2 className="font-display text-2xl font-bold mb-2">Need help with a damaged order?</h2>
          <p className="text-white/70 text-sm mb-6">Contact support with your order number and photographs.</p>
          <div className="flex flex-col sm:flex-row justify-center gap-3">
            <a href={`mailto:${SUPPORT_EMAIL}?subject=${encodeURIComponent("Damaged order request")}`} className="inline-flex items-center justify-center gap-2 px-6 py-3 bg-gold text-[#0B3D2E] font-bold rounded-xl">
              <Mail size={17}/> Email Support
            </a>
            <a href={WHATSAPP_URL} target="_blank" rel="noreferrer" className="inline-flex items-center justify-center gap-2 px-6 py-3 bg-white/10 text-white font-bold rounded-xl border border-white/20">
              <MessageCircle size={17}/> WhatsApp Support
            </a>
          </div>
        </div>
      </main>
      <Footer />
    </div>
  );
};

export default ReturnPolicy;
