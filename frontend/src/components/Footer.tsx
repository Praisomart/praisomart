import { Link } from "react-router-dom";
import { motion } from "framer-motion";
import { Instagram, Youtube, Mail, Phone, MapPin, ArrowUpRight } from "lucide-react";

const Footer = () => {
  return (
    <footer className="bg-primary text-primary-foreground relative overflow-hidden">
      {/* Decorative bg */}
      <motion.div
        className="absolute top-0 right-0 w-80 h-80 rounded-full bg-gold/5"
        animate={{ scale: [1, 1.15, 1] }}
        transition={{ duration: 12, repeat: Infinity }}
      />

      <div className="container mx-auto px-4 py-20 relative z-10">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-12">
          {/* Brand */}
          <motion.div
            initial={{ opacity: 0, y: 30 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true }}
          >
            <div className="flex items-center gap-3 mb-4">
              <img src="/praisomart-logo.svg?v=20261204-logo-fix" alt="Praisomart logo" className="h-16 w-16 rounded-full bg-white object-contain" />
              <h3 className="font-display text-2xl font-bold">Praiso Mart</h3>
            </div>
            <p className="text-sm text-primary-foreground/60 mb-6 leading-relaxed">
              Where Elegance Meets Tradition. Curating the finest Indian ethnic wear since 2020.
            </p>
            <div className="flex gap-3">
              <motion.a
                href="https://www.instagram.com/prais_omart/"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="Follow Praisomart on Instagram"
                title="Instagram"
                className="w-10 h-10 rounded-full border border-primary-foreground/15 flex items-center justify-center hover:bg-gold hover:border-gold hover:text-gold-foreground transition-all duration-300"
                whileHover={{ scale: 1.15, y: -2 }}
                whileTap={{ scale: 0.9 }}
              >
                <Instagram size={16} />
              </motion.a>
              <motion.a
                href="https://www.youtube.com/@Praisomart_07"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="Subscribe to Praisomart on YouTube"
                title="YouTube"
                className="w-10 h-10 rounded-full border border-primary-foreground/15 flex items-center justify-center hover:bg-gold hover:border-gold hover:text-gold-foreground transition-all duration-300"
                whileHover={{ scale: 1.15, y: -2 }}
                whileTap={{ scale: 0.9 }}
              >
                <Youtube size={16} />
              </motion.a>
            </div>
          </motion.div>

          {/* Quick Links */}
          <motion.div
            initial={{ opacity: 0, y: 30 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true }}
            transition={{ delay: 0.1 }}
          >
            <h4 className="font-display text-lg font-semibold mb-5">Quick Links</h4>
            <ul className="space-y-3">
              {[
                { name: "Home", href: "/" },
                { name: "Sarees", href: "/products?category=Sarees" },
                { name: "Leggings", href: "/products?category=Leggings" },
                { name: "Tops", href: "/products?category=Tops" },
                { name: "New Arrivals", href: "/products" },
              ].map((link) => (
                <li key={link.name}>
                  <Link to={link.href} className="group flex items-center gap-1 text-sm text-primary-foreground/60 hover:text-gold transition-colors">
                    {link.name}
                    <ArrowUpRight size={12} className="opacity-0 group-hover:opacity-100 transition-opacity" />
                  </Link>
                </li>
              ))}
            </ul>
          </motion.div>

          {/* Customer Service */}
          <motion.div
            initial={{ opacity: 0, y: 30 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true }}
            transition={{ delay: 0.2 }}
          >
            <h4 className="font-display text-lg font-semibold mb-5">Customer Service</h4>
            <ul className="space-y-3">
              {[
                { name: "FAQ", href: "/faq" },
                { name: "Privacy Policy", href: "/privacy-policy" },
                { name: "Return Policy", href: "/return-policy" },
              ].map((link) => (
                <li key={link.name}>
                  <Link to={link.href} className="group flex items-center gap-1 text-sm text-primary-foreground/60 hover:text-gold transition-colors">
                    {link.name}
                    <ArrowUpRight size={12} className="opacity-0 group-hover:opacity-100 transition-opacity" />
                  </Link>
                </li>
              ))}
            </ul>
          </motion.div>

          {/* Contact */}
          <motion.div
            initial={{ opacity: 0, y: 30 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true }}
            transition={{ delay: 0.3 }}
          >
            <h4 className="font-display text-lg font-semibold mb-5">Contact Us</h4>
            <ul className="space-y-4">
              <li className="flex items-start gap-3 text-sm text-primary-foreground/60">
                <MapPin size={16} className="mt-0.5 shrink-0 text-gold" />
                Praiso Mart, Tamil Nadu, India
              </li>
              <li className="flex items-center gap-3 text-sm text-primary-foreground/60">
                <Phone size={16} className="shrink-0 text-gold" />
                <a href="tel:+919566987450" className="hover:text-gold transition-colors">+91 95669 87450</a>
              </li>
              <li className="flex items-center gap-3 text-sm text-primary-foreground/60">
                <Mail size={16} className="shrink-0 text-gold" />
                <a href="mailto:praisomart@gmail.com" className="hover:text-gold transition-colors">praisomart@gmail.com</a>
              </li>
            </ul>
          </motion.div>
        </div>

        <motion.div
          className="border-t border-primary-foreground/10 mt-16 pt-8 text-center"
          initial={{ opacity: 0 }}
          whileInView={{ opacity: 1 }}
          viewport={{ once: true }}
        >
          <p className="text-sm text-primary-foreground/40">
            © 2025 Praiso Mart. All rights reserved.
          </p>
          <p className="mt-2 text-xs text-primary-foreground/45">
            Developed by{" "}
            <a
              href="https://www.creinx.com/"
              target="_blank"
              rel="noopener noreferrer"
              aria-label="Visit the Creinx website (opens in a new tab)"
              className="font-semibold text-primary-foreground/65 underline-offset-4 transition-colors hover:text-gold hover:underline"
            >
              Creinx
            </a>
          </p>
        </motion.div>
      </div>
    </footer>
  );
};

export default Footer;
